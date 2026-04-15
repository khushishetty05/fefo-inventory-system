package com.fefo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * ReceiveShipmentDTO  (Data Transfer Object)
 * ─────────────────────────────────────────────────────────────────
 * Represents the JSON body that the frontend sends to
 * POST /api/inventory/receive.
 *
 * Example JSON:
 * {
 *   "itemName"   : "Whole Milk",
 *   "quantity"   : 20.0,
 *   "unit"       : "litre",
 *   "expiryDate" : "2026-04-25"
 * }
 *
 * Bean Validation annotations (@NotBlank, @NotNull, @DecimalMin)
 * cause Spring to return HTTP 400 automatically if the payload is
 * malformed, before the request even reaches the service layer.
 */
public class ReceiveShipmentDTO {

    @NotBlank(message = "itemName is required")
    private String itemName;

    @NotNull(message = "quantity is required")
    @DecimalMin(value = "0.01", message = "quantity must be greater than 0")
    private BigDecimal quantity;

    @NotBlank(message = "unit is required")
    private String unit;

    /**
     * ISO-8601 date string (YYYY-MM-DD).
     * Jackson automatically maps this to LocalDate if the field
     * type in the service layer expects it.
     */
    @NotBlank(message = "expiryDate is required")
    private String expiryDate;

    /**
     * Optional price for the entire shipment.
     * If not provided, it defaults to 0.
     */
    private BigDecimal price;

    // ── Getters & Setters ────────────────────────────────────────
    public String     getItemName()                    { return itemName; }
    public void       setItemName(String itemName)     { this.itemName = itemName; }

    public BigDecimal getQuantity()                    { return quantity; }
    public void       setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public String     getUnit()                        { return unit; }
    public void       setUnit(String unit)             { this.unit = unit; }

    public String     getExpiryDate()                  { return expiryDate; }
    public void       setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public BigDecimal getPrice()                       { return price; }
    public void       setPrice(BigDecimal price)       { this.price = price; }
}
