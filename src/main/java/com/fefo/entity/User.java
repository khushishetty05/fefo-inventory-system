package com.fefo.entity;

import jakarta.persistence.*;

/**
 * User
 * ─────────────────────────────────────────────────────────────────
 * JPA entity mapped to the {@code users} table.
 *
 * Each user belongs to one outlet and has a role (owner / manager).
 * The password field stores a BCrypt hash — never plain text.
 *
 * Spring Security's {@code UserDetailsService} implementation
 * queries this entity during the login process.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /** BCrypt-hashed password (never stored as plain text). */
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Column(name = "role", nullable = false, columnDefinition = "ENUM('owner','manager')")
    private String role;

    @Column(name = "outlet_id", nullable = false)
    private Integer outletId;

    // ── Constructors ─────────────────────────────────────────────

    /** Default no-arg constructor required by JPA. */
    public User() {}

    public User(String username, String password, String role, Integer outletId) {
        this.username = username;
        this.password = password;
        this.role     = role;
        this.outletId = outletId;
    }

    // ── Getters & Setters ────────────────────────────────────────

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getOutletId() {
        return outletId;
    }

    public void setOutletId(Integer outletId) {
        this.outletId = outletId;
    }
}
