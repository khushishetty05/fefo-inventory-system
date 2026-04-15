package com.fefo.repository;

import com.fefo.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * BatchRepository
 * ─────────────────────────────────────────────────────────────────
 * Spring Data JPA generates the actual JDBC implementation at
 * runtime — we only declare the method signatures + JPQL queries.
 *
 * Two custom queries are defined:
 * 1. findFefoBatches – for the FEFO deduction loop
 * 2. findExpiringBatches – for the 48-hour alert panel
 */
@Repository
public interface BatchRepository extends JpaRepository<Batch, Integer> {

       /**
        * FEFO Query — returns ALL non-empty batches for a given item,
        * sorted by expiry_date ASC (soonest first).
        *
        * The service layer iterates this list top-to-bottom,
        * deducting from the head until the requested quantity is met.
        *
        * JPQL note: "b.quantityRemaining > 0" filters out fully-consumed
        * batches so we never touch a zero-stock row.
        *
        * @param itemId the ingredient we are consuming
        * @return ordered list of batches available for deduction
        */
       @Query("SELECT b FROM Batch b " +
                     "WHERE b.itemId = :itemId " +
                     "  AND b.quantityRemaining > 0 " +
                     "ORDER BY b.expiryDate ASC")
       List<Batch> findFefoBatches(@Param("itemId") Integer itemId);

       /**
        * Alert Query — returns batches belonging to an outlet whose
        * stock will expire within 48 hours from NOW.
        *
        * JOIN: We join Batch → Item on item_id to filter by outlet_id.
        *
        * DATE condition:
        * b.expiryDate < (CURRENT_DATE + 2 days)
        * This covers everything expiring today, tomorrow, or day-after.
        *
        * Note: CURRENT_DATE is a JPQL built-in function that evaluates
        * to today's date in the database server's timezone.
        *
        * @param outletId the kitchen outlet to check
        * @return batches that are about to expire
        */
       @Query(value = "SELECT b.* FROM batches b " +
                     "JOIN items i ON b.item_id = i.item_id " +
                     "WHERE i.outlet_id = :outletId " +
                     "  AND b.quantity_remaining > 0 " +
                     "  AND b.expiry_date < DATE_ADD(CURDATE(), INTERVAL 2 DAY)", nativeQuery = true)
       List<Batch> findExpiringBatches(@Param("outletId") Integer outletId);

       /**
        * Sum Query — calculates total available stock for one item.
        * Used by the service layer to validate that we have enough
        * stock BEFORE starting the FEFO deduction loop.
        *
        * Returns null if there are no rows (coalesce handled in service).
        *
        * @param itemId the ingredient to check
        * @return total quantity_remaining across all non-empty batches
        */
       @Query("SELECT SUM(b.quantityRemaining) FROM Batch b " +
                     "WHERE b.itemId = :itemId " +
                     "  AND b.quantityRemaining > 0")
       java.math.BigDecimal sumRemainingByItem(@Param("itemId") Integer itemId);

       /**
        * Inventory Stats Query — aggregates the total remaining quantity
        * for every ingredient in an outlet, grouped by item.
        *
        * Uses LEFT JOIN so that items with zero active batches still
        * appear in the result set with a quantity of 0 (via COALESCE).
        *
        * Native SQL is required because the Batch entity stores itemId
        * as a plain Integer (no @ManyToOne relationship to Item),
        * which prevents JPQL from performing the JOIN.
        *
        * @param outletId the kitchen outlet to aggregate stats for
        * @return list of Object[] rows: [name, unit, totalRemaining]
        */
       @Query(value = "SELECT i.name, i.unit, COALESCE(SUM(b.quantity_remaining), 0) " +
                     "FROM items i " +
                     "LEFT JOIN batches b ON i.item_id = b.item_id AND b.quantity_remaining > 0 " +
                     "WHERE i.outlet_id = :outletId " +
                     "GROUP BY i.item_id, i.name, i.unit " +
                     "ORDER BY i.name ASC", nativeQuery = true)
       List<Object[]> findInventoryStatsByOutlet(@Param("outletId") Integer outletId);

       /**
        * Max Batch ID Query — finds the highest batch_id for a given item.
        * Used by the Receive Shipment feature to determine the next
        * batch number for a new delivery.
        *
        * Returns null if there are no batches for this item yet.
        *
        * @param itemId the ingredient to check
        * @return the highest batch_id, or null if no batches exist
        */
       @Query("SELECT MAX(b.batchId) FROM Batch b WHERE b.itemId = :itemId")
       Integer findMaxBatchIdByItemId(@Param("itemId") Integer itemId);
}
