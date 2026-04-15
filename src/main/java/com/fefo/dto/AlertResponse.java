package com.fefo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * AlertResponse  (Data Transfer Object)
 * ─────────────────────────────────────────────────────────────────
 * Represents one expiring-batch alert returned by
 * GET /api/alerts/{outlet_id}.
 *
 * The frontend renders these in the red "48-Hour Alerts" panel.
 *
 * Example JSON array element:
 * {
 *   "batchId"          : 3,
 *   "itemId"           : 2,
 *   "itemName"         : "Whole Milk",
 *   "unit"             : "litre",
 *   "quantityRemaining": 4.00,
 *   "expiryDate"       : "2025-06-18",
 *   "costPerUnit"      : 60.00
 * }
 */
public class AlertResponse {

    private Integer   batchId;
    private Integer   itemId;
    private String    itemName;
    private String    unit;
    private BigDecimal quantityRemaining;
    private LocalDate expiryDate;
    private BigDecimal costPerUnit;

    // ── Constructor ──────────────────────────────────────────────
    public AlertResponse(Integer batchId, Integer itemId, String itemName,
                         String unit, BigDecimal quantityRemaining,
                         LocalDate expiryDate, BigDecimal costPerUnit) {
        this.batchId           = batchId;
        this.itemId            = itemId;
        this.itemName          = itemName;
        this.unit              = unit;
        this.quantityRemaining = quantityRemaining;
        this.expiryDate        = expiryDate;
        this.costPerUnit       = costPerUnit;
    }

    // ── Getters (Jackson serialises fields via these) ────────────
    public Integer    getBatchId()           { return batchId; }
    public Integer    getItemId()            { return itemId; }
    public String     getItemName()          { return itemName; }
    public String     getUnit()              { return unit; }
    public BigDecimal getQuantityRemaining() { return quantityRemaining; }
    public LocalDate  getExpiryDate()        { return expiryDate; }
    public BigDecimal getCostPerUnit()       { return costPerUnit; }
}
