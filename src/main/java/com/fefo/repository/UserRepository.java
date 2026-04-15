package com.fefo.repository;

import com.fefo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * UserRepository
 * ─────────────────────────────────────────────────────────────────
 * Spring Data JPA repository for the {@code users} table.
 *
 * The single custom finder method {@code findByUsername} is used by
 * {@code CustomUserDetailsService} during the Spring Security
 * login flow to load a user by their unique username.
 *
 * Spring Data auto-generates the SQL query from the method name:
 *   SELECT * FROM users WHERE username = ?
 */
public interface UserRepository extends JpaRepository<User, Integer> {

    /**
     * Find a user by their unique username.
     *
     * @param username the login name to search for
     * @return an Optional containing the User if found, empty otherwise
     */
    Optional<User> findByUsername(String username);
}
