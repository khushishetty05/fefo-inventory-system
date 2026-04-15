package com.fefo.controller;

import com.fefo.entity.Outlet;
import com.fefo.entity.User;
import com.fefo.repository.OutletRepository;
import com.fefo.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AuthController
 * ─────────────────────────────────────────────────────────────────
 * Handles user registration (sign-up) and session introspection.
 *
 * Endpoints:
 *   POST /api/auth/register  →  creates a new user + dedicated outlet
 *   GET  /api/auth/me        →  returns the logged-in user's profile
 *
 * The /register endpoint is whitelisted in SecurityConfig so that
 * unauthenticated users can access it from the signup page.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final OutletRepository outletRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository,
                          OutletRepository outletRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository   = userRepository;
        this.outletRepository = outletRepository;
        this.passwordEncoder  = passwordEncoder;
    }

    /**
     * Registers a new user with a dedicated, isolated outlet.
     *
     * Expects JSON body: { "username": "...", "password": "..." }
     *
     * Business rules:
     *   • Username must be unique (checked against DB).
     *   • Password is hashed with BCrypt before storage.
     *   • A new Outlet is auto-created for the user (e.g., "alice's Kitchen").
     *   • New users default to role "manager".
     *
     * @return 200 on success, 400 if username is taken or input is invalid
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(
            @RequestBody Map<String, String> request) {

        String username = request.get("username");
        String password = request.get("password");

        // ── Input validation ─────────────────────────────────────
        if (username == null || username.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Username is required."));
        }
        if (password == null || password.length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Password must be at least 6 characters."));
        }

        username = username.trim();

        // ── Check for duplicate username ─────────────────────────
        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Username '" + username + "' is already taken."));
        }

        // ── Create a dedicated Outlet for this new user ──────────
        Outlet outlet = new Outlet();
        outlet.setName(username + "'s Kitchen");
        outlet.setLocation("Default Location");
        outletRepository.save(outlet);  // auto-generates outlet_id

        // ── Create and save the new user ─────────────────────────
        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoder.encode(password));   // BCrypt hash
        newUser.setRole("manager");                              // default role
        newUser.setOutletId(outlet.getOutletId());               // link to new outlet

        userRepository.save(newUser);

        return ResponseEntity.ok(
                Map.of("message", "Account created successfully! Redirecting to login…"));
    }

    /**
     * Returns the profile of the currently logged-in user.
     *
     * The frontend calls this on page load to discover the user's
     * outlet_id, which it then uses for all subsequent API calls.
     *
     * @param userDetails injected by Spring Security from the session
     * @return JSON with username, role, outletId, and outletName
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> currentUser(
            @AuthenticationPrincipal UserDetails userDetails) {

        // Look up the full User entity from the database
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Authenticated user not found in DB."));

        // Look up the outlet name
        String outletName = outletRepository.findById(user.getOutletId())
                .map(Outlet::getName)
                .orElse("Unknown Outlet");

        return ResponseEntity.ok(Map.of(
                "username",   user.getUsername(),
                "role",       user.getRole(),
                "outletId",   user.getOutletId(),
                "outletName", outletName
        ));
    }
}
