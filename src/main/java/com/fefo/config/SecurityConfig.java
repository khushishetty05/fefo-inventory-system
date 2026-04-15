package com.fefo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * SecurityConfig
 * ─────────────────────────────────────────────────────────────────
 * Central Spring Security configuration for the application.
 *
 * Key decisions:
 *   • Form-based login with a custom login page at /login.
 *   • BCrypt password hashing (industry standard, adaptive cost).
 *   • CSRF disabled — the frontend uses fetch() with JSON payloads,
 *     which isn't compatible with Spring's default CSRF token flow.
 *   • Static assets (CSS, JS) are publicly accessible so the login
 *     page can load its stylesheet.
 *   • Session-based authentication: the JSESSIONID cookie persists
 *     until the browser is closed or the session times out (default
 *     30 minutes of inactivity).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Defines the security filter chain that processes every HTTP request.
     *
     * Execution order for each request:
     *   1. Is the URL in the public whitelist?  → allow through.
     *   2. Is the user authenticated (valid session)?  → allow through.
     *   3. Otherwise → redirect to /login.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            // ── URL Authorization Rules ──────────────────────────
            .authorizeHttpRequests(auth -> auth
                // Public: login page + static assets needed by the login page
                .requestMatchers(
                    "/login",
                    "/login.html",
                    "/signup",
                    "/signup.html",
                    "/api/auth/register",
                    "/login.css",
                    "/style.css",
                    "/css/**",
                    "/js/**"
                ).permitAll()
                // Everything else requires authentication
                .anyRequest().authenticated()
            )

            // ── Form Login ──────────────────────────────────────
            .formLogin(form -> form
                .loginPage("/login")                    // Our custom login page
                .loginProcessingUrl("/login")           // POST target (Spring handles this)
                .defaultSuccessUrl("/index.html", true) // After login → dashboard
                .failureUrl("/login?error=true")        // On bad credentials
                .permitAll()
            )

            // ── Logout ──────────────────────────────────────────
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .permitAll()
            )

            // ── CSRF disabled for development ───────────────────
            // The Vanilla JS frontend uses fetch() with JSON bodies.
            // Spring's CSRF token mechanism requires a hidden form field
            // or a custom header, which would add unnecessary complexity.
            .csrf(csrf -> csrf.disable());

        return http.build();
    }

    /**
     * BCryptPasswordEncoder bean.
     *
     * BCrypt is an adaptive hashing function — it automatically includes
     * a random salt and a configurable cost factor (default 10 = 2^10
     * rounds of hashing). This makes brute-force attacks impractical.
     *
     * Spring Security uses this bean automatically when comparing the
     * submitted password against the stored hash during login.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
