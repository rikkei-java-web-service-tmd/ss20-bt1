package com.re.employee_managment_system.controllers;

import com.re.employee_managment_system.entity.Employee;
import com.re.employee_managment_system.entity.Token;
import com.re.employee_managment_system.payload.request.LoginRequest;
import com.re.employee_managment_system.payload.request.TokenRefreshRequest;
import com.re.employee_managment_system.payload.response.JwtResponse;
import com.re.employee_managment_system.payload.response.MessageResponse;
import com.re.employee_managment_system.payload.response.TokenRefreshResponse;
import com.re.employee_managment_system.repository.EmployeeRepository;
import com.re.employee_managment_system.repository.TokenRepository;
import com.re.employee_managment_system.security.jwt.JwtUtils;
import com.re.employee_managment_system.security.services.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    TokenRepository tokenRepository;

    @Autowired
    JwtUtils jwtUtils;

    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);
        
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        String refreshToken = jwtUtils.generateRefreshToken(userDetails.getUsername());

        Employee employee = employeeRepository.findById(userDetails.getId()).orElseThrow();

        // Save tokens
        saveUserToken(employee, jwt, "ACCESS");
        saveUserToken(employee, refreshToken, "REFRESH");

        // MUST use Stream API for roles
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return ResponseEntity.ok(new JwtResponse(jwt, refreshToken, userDetails.getId(),
                userDetails.getUsername(), roles));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshtoken(@Valid @RequestBody TokenRefreshRequest request) {
        String requestRefreshToken = request.getRefreshToken();

        // 1. Check if token exists in DB and is valid
        return tokenRepository.findByTokenValue(requestRefreshToken)
            .filter(token -> !token.isExpired() && !token.isRevoked() && token.getTokenType().equals("REFRESH"))
            .map(token -> {
                // 2. Validate JWT signature/expiration
                if (jwtUtils.validateJwtToken(requestRefreshToken)) {
                    String username = jwtUtils.getUserNameFromJwtToken(requestRefreshToken);
                    Employee employee = employeeRepository.findByUsername(username).orElseThrow();
                    
                    // Generate new access token
                    String newAccessToken = jwtUtils.generateTokenFromUsername(username);
                    
                    // Save new access token
                    saveUserToken(employee, newAccessToken, "ACCESS");
                    
                    return ResponseEntity.ok(new TokenRefreshResponse(newAccessToken, requestRefreshToken));
                } else {
                    return ResponseEntity.status(401).body(new MessageResponse("Refresh token is expired or invalid!"));
                }
            })
            .orElse(ResponseEntity.status(401).body((TokenRefreshResponse) null));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logoutUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserDetailsImpl) {
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            Long employeeId = userDetails.getId();

            // Must use Stream API to update all tokens to revoked/expired
            List<Token> validTokens = tokenRepository.findAllValidTokenByEmployee(employeeId);
            
            validTokens.stream().forEach(token -> {
                token.setRevoked(true);
                token.setExpired(true);
            });
            
            tokenRepository.saveAll(validTokens);
        }

        // Clean up security context
        SecurityContextHolder.clearContext();
        
        return ResponseEntity.ok(new MessageResponse("Log out successful!"));
    }

    private void saveUserToken(Employee employee, String jwtToken, String tokenType) {
        Token token = new Token();
        token.setEmployee(employee);
        token.setTokenValue(jwtToken);
        token.setTokenType(tokenType);
        token.setExpired(false);
        token.setRevoked(false);
        tokenRepository.save(token);
    }
}
