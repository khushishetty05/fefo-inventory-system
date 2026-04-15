package com.fefo.repository;

import com.fefo.entity.ConsumptionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * ConsumptionLogRepository
 * ─────────────────────────────────────────────────────────────────
 * Spring Data JPA provides the standard save(), findById(), etc.
 *
 * Custom queries:
 * 1. findWastageLogs – for the Wastage Analytics Ledger feature.
 */
@Repository
public interface ConsumptionLogRepository extends JpaRepository<ConsumptionLog, Integer> {

    /**
     * Wastage Ledger Query — returns all wastage log entries for a
     * given outlet where the log_date falls on or after the start date.
     *
     * Joins consumption_logs → items (for name/unit) and
     * consumption_logs → batches (for cost_per_unit to compute loss).
     *
     * The estimated loss is calculated database-side as:
     *   quantity_used × cost_per_unit
     *
     * Results are ordered by log_date DESC (most recent first).
     *
     * Native SQL is used because the entity relationships are stored
     * as plain Integer foreign keys (no @ManyToOne), preventing JPQL
     * from performing the JOINs.
     *
     * @param outletId  the kitchen outlet to filter by
     * @param startDate the earliest log_date to include
     * @return list of Object[] rows: [name, unit, quantity_used, log_date, estimated_loss]
     */
    @Query(value = "SELECT i.name, i.unit, c.quantity_used, c.log_date, " +
                   "       (c.quantity_used * b.cost_per_unit) AS estimated_loss " +
                   "FROM consumption_logs c " +
                   "JOIN items i ON c.item_id = i.item_id " +
                   "JOIN batches b ON c.batch_id = b.batch_id " +
                   "WHERE c.log_type = 'wastage' " +
                   "  AND i.outlet_id = :outletId " +
                   "  AND c.log_date >= :startDate " +
                   "ORDER BY c.log_date DESC", nativeQuery = true)
    List<Object[]> findWastageLogs(@Param("outletId") Integer outletId,
                                   @Param("startDate") LocalDate startDate);
}
