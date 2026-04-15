package com.fefo.service;

import com.fefo.entity.User;
import com.fefo.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * CustomUserDetailsService
 * ─────────────────────────────────────────────────────────────────
 * Implements Spring Security's {@link UserDetailsService} interface
 * to bridge our MySQL {@code users} table with Spring Security's
 * authentication mechanism.
 *
 * How it fits into the login flow:
 *   1. User submits the login form (POST /login).
 *   2. Spring Security intercepts the request.
 *   3. It calls {@code loadUserByUsername()} with the submitted username.
 *   4. We query the database via {@code UserRepository}.
 *   5. If found, we return a Spring Security {@code UserDetails} object
 *      containing the username, hashed password, and role(s).
 *   6. Spring Security compares the submitted password (after BCrypt
 *      hashing) with the stored hash. If they match → login succeeds.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /** Constructor injection — Spring autowires the repository. */
    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Loads a user from the database by username.
     *
     * @param username the username submitted on the login form
     * @return a Spring Security {@code UserDetails} object
     * @throws UsernameNotFoundException if no user with that name exists
     */
    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        // Query our MySQL users table
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found: " + username));

        // Build and return a Spring Security UserDetails object.
        // The role is prefixed with "ROLE_" by Spring Security convention
        // (e.g., "owner" → "ROLE_OWNER").
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())          // BCrypt hash from DB
                .roles(user.getRole().toUpperCase())   // e.g., "ROLE_OWNER"
                .build();
    }
}
