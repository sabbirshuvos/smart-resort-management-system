package com.srms.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.user.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole_Name(String roleName);

    @Query("select u.id from User u where u.role.name = :roleName and u.enabled = true")
    List<Long> findEnabledIdsByRoleName(@Param("roleName") String roleName);
}
