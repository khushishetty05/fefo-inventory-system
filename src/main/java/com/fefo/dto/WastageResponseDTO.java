package com.fefo.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * WastageResponseDTO
 * ─────────────────────────────────────────────────────────────────
 * Wraps the entire Wastage Analytics Ledger API response.
 *
 * Contains:
 *  - totalLoss  — sum of all estimatedLoss values for the period.
 *  - logs       — ordered list of individual wastage log DTOs.
 *
 * Serialised to JSON by Jackson and consumed by the frontend's
 * fetchWastageLedger() function.
 */
public class WastageResponseDTO {

    private BigDecimal          totalLoss;
    private List<WastageLogDTO> logs;

    // ── Constructor ──────────────────────────────────────────────
    public WastageResponseDTO(BigDecimal totalLoss, List<WastageLogDTO> logs) {
        this.totalLoss = totalLoss;
        this.logs      = logs;
    }

    // ── Getters & Setters ────────────────────────────────────────
    public BigDecimal          getTotalLoss() { return totalLoss; }
    public void                setTotalLoss(BigDecimal t) { this.totalLoss = t; }

    public List<WastageLogDTO> getLogs()      { return logs; }
    public void                setLogs(List<WastageLogDTO> l) { this.logs = l; }
}
