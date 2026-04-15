package com.fefo.entity;

import jakarta.persistence.*;

/**
 * Item Entity
 * ─────────────────────────────────────────────────────────────────
 * Maps to the `items` table.
 * Represents one type of ingredient tracked by an outlet.
 */
@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Integer itemId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Unit of measurement, e.g. "kg", "litre", "piece". */
    @Column(name = "unit", nullable = false, length = 20)
    private String unit;

    @Column(name = "outlet_id", nullable = false)
    private Integer outletId;

    // ── Constructors ─────────────────────────────────────────────
    public Item() {}

    // ── Getters & Setters ────────────────────────────────────────
    public Integer getItemId()               { return itemId; }
    public void    setItemId(Integer itemId) { this.itemId = itemId; }

    public String  getName()                 { return name; }
    public void    setName(String name)      { this.name = name; }

    public String  getUnit()                 { return unit; }
    public void    setUnit(String unit)      { this.unit = unit; }

    public Integer getOutletId()             { return outletId; }
    public void    setOutletId(Integer id)   { this.outletId = id; }
}
