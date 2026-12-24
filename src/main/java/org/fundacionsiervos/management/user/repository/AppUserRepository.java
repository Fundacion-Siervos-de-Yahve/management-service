package org.fundacionsiervos.management.user.repository;

import org.fundacionsiervos.management.user.entity.AppUser;
import org.fundacionsiervos.management.user.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);

    boolean existsByRoleAndActiveTrue(Role role);

    List<AppUser> findAllByOrderByUsername();
}
