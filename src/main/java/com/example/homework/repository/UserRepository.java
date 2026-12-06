package com.example.homework.repository;

import com.example.homework.domain.User;
import com.example.homework.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    List<User> findByRole(Role role);

    List<User> findByClazzIdAndRole(Long clazzId, Role role);

    long countByRole(Role role);

    long countByClazzIdAndRole(Long clazzId, Role role);

    List<User> findByRoleAndNameContaining(Role role, String name);
}
