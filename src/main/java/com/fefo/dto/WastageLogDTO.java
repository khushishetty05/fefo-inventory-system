package com.fefo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * WastageLogDTO
 * ─────────────────────────────────────────────────────────────────
 * Carries one row of the Wastage Analytics Ledger to the frontend.
 *
 * Each instance represents a single consumption_log entry where
 * log_type = 'wastage', enriched with the item name, unit, and
 * the estimated financial loss (quantity_used × cost_per_unit).
 */
public class WastageLogDTO {

    private String     itemName;
    private String     unit;
    private BigDecimal quantityWasted;
    private LocalDate  logDate;
    private BigDecimal estimatedLoss;

    // ── Constructor ──────────────────────────────────────────────
    public WastageLogDTO(String itemName, String unit,
                         BigDecimal quantityWasted, LocalDate logDate,
                         BigDecimal estimatedLoss) {
        this.itemName       = itemName;
        this.unit           = unit;
        this.quantityWasted = quantityWasted;
        this.logDate        = logDate;
        this.estimatedLoss  = estimatedLoss;
    }

    // ── Getters & Setters ────────────────────────────────────────
    public String     getItemName()       { return itemName; }
    public void       setItemName(String n) { this.itemName = n; }

    public String     getUnit()           { return unit; }
    public void       setUnit(String u)   { this.unit = u; }

    public BigDecimal getQuantityWasted() { return quantityWasted; }
    public void       setQuantityWasted(BigDecimal q) { this.quantityWasted = q; }

    public LocalDate  getLogDate()        { return logDate; }
    public void       setLogDate(LocalDate d) { this.logDate = d; }

    public BigDecimal getEstimatedLoss()  { return estimatedLoss; }
    public void       setEstimatedLoss(BigDecimal l) { this.estimatedLoss = l; }
}
