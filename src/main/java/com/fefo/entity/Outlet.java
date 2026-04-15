package com.fefo.entity;

import jakarta.persistence.*;

/**
 * Outlet
 * ─────────────────────────────────────────────────────────────────
 * JPA entity mapped to the {@code outlets} table.
 *
 * Each outlet represents a physical kitchen / restaurant location.
 * Every item and user belongs to exactly one outlet.
 *
 * When a new user registers, a dedicated outlet is automatically
 * created so their inventory data is fully isolated.
 */
@Entity
@Table(name = "outlets")
public class Outlet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "outlet_id")
    private Integer outletId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "location", nullable = false, length = 100)
    private String location;

    // ── Constructors ─────────────────────────────────────────────

    /** Default no-arg constructor required by JPA. */
    public Outlet() {}

    public Outlet(String name, String location) {
        this.name     = name;
        this.location = location;
    }

    // ── Getters & Setters ────────────────────────────────────────

    public Integer getOutletId() {
        return outletId;
    }

    public void setOutletId(Integer outletId) {
        this.outletId = outletId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
