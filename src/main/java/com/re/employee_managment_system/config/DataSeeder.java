package com.re.employee_managment_system.config;

import com.re.employee_managment_system.entity.ERole;
import com.re.employee_managment_system.entity.Employee;
import com.re.employee_managment_system.entity.Role;
import com.re.employee_managment_system.repository.EmployeeRepository;
import com.re.employee_managment_system.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner initData(RoleRepository roleRepository, EmployeeRepository employeeRepository, PasswordEncoder encoder) {
        return args -> {
            if (roleRepository.count() == 0) {
                roleRepository.save(new Role(null, ERole.ROLE_USER));
                roleRepository.save(new Role(null, ERole.ROLE_MODERATOR));
                roleRepository.save(new Role(null, ERole.ROLE_ADMIN));
            }

            if (!employeeRepository.existsByUsername("admin")) {
                Employee employee = new Employee("admin", encoder.encode("password123"));
                Set<Role> roles = new HashSet<>();
                Role adminRole = roleRepository.findByName(ERole.ROLE_ADMIN)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
                roles.add(adminRole);
                employee.setRoles(roles);
                employeeRepository.save(employee);
            }
        };
    }
}
