package com.re.employee_managment_system.repository;

import com.re.employee_managment_system.entity.ERole;
import com.re.employee_managment_system.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Integer> {
    Optional<Role> findByName(ERole name);
}
