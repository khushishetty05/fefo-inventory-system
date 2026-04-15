package com.fefo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * ConsumptionLog Entity
 * ─────────────────────────────────────────────────────────────────
 * Maps to the `consumption_logs` table.
 *
 * One row is inserted for EVERY batch that the FEFO algorithm
 * touches during a single consume request.
 *
 * Example:  A request to consume 5 kg of Chicken Breast might
 *           deduct 2.5 kg from batch #1 and 2.5 kg from batch #2,
 *           which would create TWO rows in this table.
 *
 * LogType enum mirrors the MySQL ENUM('billed','wastage') column.
 */
@Entity
@Table(name = "consumption_logs")
public class ConsumptionLog {

    // ── LogType Enum ─────────────────────────────────────────────
    /**
     * 'billed'  – ingredient used in a dish that was sold to a customer.
     * 'wastage' – ingredient discarded due to spoilage / overproduction.
     */
    public enum LogType {
        billed, wastage
    }

    // ── Primary Key ──────────────────────────────────────────────
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Integer logId;

    // ── Foreign Keys ─────────────────────────────────────────────
    @Column(name = "item_id", nullable = false)
    private Integer itemId;

    @Column(name = "batch_id", nullable = false)
    private Integer batchId;

    // ── Log Fields ───────────────────────────────────────────────
    @Column(name = "quantity_used", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityUsed;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    /**
     * Stored as the string value of the enum ('billed' or 'wastage')
     * so it matches the MySQL ENUM column directly.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "log_type", nullable = false)
    private LogType logType;

    // ── Constructors ─────────────────────────────────────────────
    public ConsumptionLog() {}

    /**
     * Convenience constructor used by the service layer so we don't
     * have to call six setters every time we create a log entry.
     */
    public ConsumptionLog(Integer itemId, Integer batchId,
                          BigDecimal quantityUsed, LocalDate logDate,
                          LogType logType) {
        this.itemId       = itemId;
        this.batchId      = batchId;
        this.quantityUsed = quantityUsed;
        this.logDate      = logDate;
        this.logType      = logType;
    }

    // ── Getters & Setters ────────────────────────────────────────
    public Integer    getLogId()                  { return logId; }
    public void       setLogId(Integer logId)     { this.logId = logId; }

    public Integer    getItemId()                 { return itemId; }
    public void       setItemId(Integer itemId)   { this.itemId = itemId; }

    public Integer    getBatchId()                { return batchId; }
    public void       setBatchId(Integer batchId) { this.batchId = batchId; }

    public BigDecimal getQuantityUsed()           { return quantityUsed; }
    public void       setQuantityUsed(BigDecimal q){ this.quantityUsed = q; }

    public LocalDate  getLogDate()                { return logDate; }
    public void       setLogDate(LocalDate d)     { this.logDate = d; }

    public LogType    getLogType()                { return logType; }
    public void       setLogType(LogType t)       { this.logType = t; }
}
