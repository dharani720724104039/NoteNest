package com.notenest.repository;

import com.notenest.entity.User;
import com.notenest.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findTop10ByRoleAndActiveTrueOrderByContributionScoreDesc(Role role);

    List<User> findAllByOrderByCreatedAtDesc();

    long countByRole(Role role);

    long countByActiveTrue();
}
