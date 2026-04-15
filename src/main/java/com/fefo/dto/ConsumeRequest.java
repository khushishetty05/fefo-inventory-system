package com.fefo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * ConsumeRequest (Data Transfer Object)
 * ─────────────────────────────────────────────────────────────────
 * Represents the JSON body that the frontend sends to
 * POST /api/consume.
 *
 * Example JSON:
 * {
 * "item_id" : 1,
 * "quantity_used": 5.0,
 * "log_type" : "billed",
 * "outlet_id" : 1
 * }
 *
 * Bean Validation annotations (@NotNull, @DecimalMin) cause Spring
 * to return HTTP 400 automatically if the payload is malformed,
 * before the request even reaches the service layer.
 */
public class ConsumeRequest {

    @NotNull(message = "item_id is required")
    private Integer itemId;

    @NotNull(message = "quantity_used is required")
    @DecimalMin(value = "0.01", message = "quantity_used must be greater than 0")
    private BigDecimal quantityUsed;

    /**
     * Must be either "billed" or "wastage".
     * Validated manually in the service because ENUM validation
     * is simpler to handle there for clear error messages.
     */
    @NotNull(message = "log_type is required")
    private String logType;

    @NotNull(message = "outlet_id is required")
    private Integer outletId;

    // ── Getters & Setters ────────────────────────────────────────
    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public BigDecimal getQuantityUsed() {
        return quantityUsed;
    }

    public void setQuantityUsed(BigDecimal q) {
        this.quantityUsed = q;
    }

    public String getLogType() {
        return logType;
    }

    public void setLogType(String logType) {
        this.logType = logType;
    }

    public Integer getOutletId() {
        return outletId;
    }

    public void setOutletId(Integer outletId) {
        this.outletId = outletId;
    }
}
