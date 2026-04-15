package com.fefo.dto;

import java.math.BigDecimal;

/**
 * IngredientStatDTO  (Data Transfer Object)
 * ─────────────────────────────────────────────────────────────────
 * Represents one ingredient's aggregated inventory statistics,
 * returned by GET /api/inventory/stats/{outlet_id}.
 *
 * The frontend renders these as individual stat cards in the
 * "Ingredient Inventory Stats" dashboard section.
 *
 * Example JSON array element:
 * {
 *   "ingredientName"         : "Chicken Breast",
 *   "totalQuantityRemaining" : 27.50,
 *   "unit"                   : "kg"
 * }
 */
public class IngredientStatDTO {

    private String     ingredientName;
    private BigDecimal totalQuantityRemaining;
    private String     unit;

    // ── Constructor ──────────────────────────────────────────────
    public IngredientStatDTO(String ingredientName,
                             BigDecimal totalQuantityRemaining,
                             String unit) {
        this.ingredientName         = ingredientName;
        this.totalQuantityRemaining = totalQuantityRemaining;
        this.unit                   = unit;
    }

    // ── Getters (Jackson serialises fields via these) ────────────
    public String     getIngredientName()         { return ingredientName; }
    public BigDecimal getTotalQuantityRemaining()  { return totalQuantityRemaining; }
    public String     getUnit()                   { return unit; }
}
