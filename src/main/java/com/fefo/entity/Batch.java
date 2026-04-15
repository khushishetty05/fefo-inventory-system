package com.fefo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Batch Entity
 * ─────────────────────────────────────────────────────────────────
 * Maps to the `batches` table.
 *
 * Each row represents one purchase / delivery of an ingredient.
 * The FEFO algorithm reads batches ordered by expiry_date ASC and
 * deducts from quantity_remaining until the requested amount is met.
 *
 * Why BigDecimal for quantities?
 *   • Floating-point types (float/double) can accumulate rounding
 *     errors in financial / inventory calculations.  BigDecimal
 *     gives us exact decimal arithmetic.
 */
@Entity
@Table(name = "batches")
public class Batch {

    // ── Primary Key ──────────────────────────────────────────────
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "batch_id")
    private Integer batchId;

    // ── Foreign Keys ─────────────────────────────────────────────
    // We only store the IDs here (no @ManyToOne join) to keep the
    // service layer simple and avoid unnecessary JOIN fetches.
    @Column(name = "item_id", nullable = false)
    private Integer itemId;

    @Column(name = "supplier_id", nullable = false)
    private Integer supplierId;

    // ── Core Business Fields ─────────────────────────────────────
    /** How many units were delivered in this batch. Immutable after insert. */
    @Column(name = "quantity_purchased", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityPurchased;

    /**
     * How many units are still available.
     * This value DECREASES as consumption_logs are created by the FEFO algorithm.
     * It starts equal to quantity_purchased.
     */
    @Column(name = "quantity_remaining", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityRemaining;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    /**
     * The key field for FEFO ordering.
     * Batches with the earliest expiry_date must be consumed first.
     */
    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "cost_per_unit", nullable = false, precision = 10, scale = 2)
    private BigDecimal costPerUnit;

    // ── Constructors ─────────────────────────────────────────────
    public Batch() {}  // JPA requires a no-arg constructor

    // ── Getters & Setters ────────────────────────────────────────
    public Integer getBatchId()                 { return batchId; }
    public void   setBatchId(Integer batchId)   { this.batchId = batchId; }

    public Integer getItemId()                  { return itemId; }
    public void   setItemId(Integer itemId)     { this.itemId = itemId; }

    public Integer getSupplierId()              { return supplierId; }
    public void   setSupplierId(Integer id)     { this.supplierId = id; }

    public BigDecimal getQuantityPurchased()    { return quantityPurchased; }
    public void setQuantityPurchased(BigDecimal q) { this.quantityPurchased = q; }

    public BigDecimal getQuantityRemaining()    { return quantityRemaining; }
    public void setQuantityRemaining(BigDecimal q) { this.quantityRemaining = q; }

    public LocalDate getPurchaseDate()          { return purchaseDate; }
    public void setPurchaseDate(LocalDate d)    { this.purchaseDate = d; }

    public LocalDate getExpiryDate()            { return expiryDate; }
    public void setExpiryDate(LocalDate d)      { this.expiryDate = d; }

    public BigDecimal getCostPerUnit()          { return costPerUnit; }
    public void setCostPerUnit(BigDecimal c)    { this.costPerUnit = c; }
}
