package com.fefo.service;

import com.fefo.dto.AlertResponse;
import com.fefo.dto.ConsumeRequest;
import com.fefo.dto.IngredientStatDTO;
import com.fefo.dto.ReceiveShipmentDTO;
import com.fefo.dto.WastageLogDTO;
import com.fefo.dto.WastageResponseDTO;
import com.fefo.entity.Batch;
import com.fefo.entity.ConsumptionLog;
import com.fefo.entity.ConsumptionLog.LogType;
import com.fefo.entity.Item;
import com.fefo.repository.BatchRepository;
import com.fefo.repository.ConsumptionLogRepository;
import com.fefo.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * ConsumptionService
 * ─────────────────────────────────────────────────────────────────
 * Contains ALL the business logic for the two core endpoints:
 *
 * 1. getAlerts(outletId)
 * – Finds batches expiring within 48 hours for a given outlet.
 *
 * 2. consumeFefo(request)
 * – Implements the FEFO (First Expired, First Out) deduction
 * algorithm across one or more batches.
 *
 * The @Service annotation registers this class as a Spring bean so
 * it can be @Autowired into controllers.
 */
@Service
public class ConsumptionService {

    // ── Dependencies injected by Spring ─────────────────────────
    private final BatchRepository batchRepository;
    private final ConsumptionLogRepository logRepository;
    private final ItemRepository itemRepository;

    /**
     * Constructor injection is preferred over @Autowired on fields
     * because it makes dependencies explicit and easier to test.
     */
    public ConsumptionService(BatchRepository batchRepository,
            ConsumptionLogRepository logRepository,
            ItemRepository itemRepository) {
        this.batchRepository = batchRepository;
        this.logRepository = logRepository;
        this.itemRepository = itemRepository;
    }

    // ── ① Alert Service ──────────────────────────────────────────

    /**
     * Returns a list of AlertResponse DTOs for every batch in the
     * outlet that will expire within 48 hours AND still has stock.
     *
     * Steps:
     * a) Query the DB for near-expiry batches (via BatchRepository).
     * b) Collect all unique item IDs from those batches.
     * c) Batch-load the Item records for those IDs.
     * d) Build and return an AlertResponse DTO per batch.
     *
     * @param outletId the kitchen outlet to check
     * @return list of alert DTOs (may be empty if no batches expire soon)
     */
    public List<AlertResponse> getAlerts(Integer outletId) {

        // a) Find all batches that expire within 48 hours for this outlet.
        List<Batch> expiringBatches = batchRepository.findExpiringBatches(outletId);

        if (expiringBatches.isEmpty()) {
            return List.of(); // Nothing to alert — return an empty list
        }

        // b) Collect distinct item IDs so we can fetch item names in one query.
        List<Integer> itemIds = expiringBatches.stream()
                .map(Batch::getItemId)
                .distinct()
                .collect(Collectors.toList());

        // c) Fetch all relevant items and put them in a map for O(1) lookup.
        // findAllById returns a List<Item>; we convert to Map<itemId, Item>.
        Map<Integer, Item> itemMap = itemRepository.findAllById(itemIds)
                .stream()
                .collect(Collectors.toMap(Item::getItemId, Function.identity()));

        // d) Map each Batch to an AlertResponse, enriched with item name/unit.
        List<AlertResponse> alerts = new ArrayList<>();
        for (Batch batch : expiringBatches) {
            Item item = itemMap.get(batch.getItemId());
            String itemName = (item != null) ? item.getName() : "Unknown";
            String unit = (item != null) ? item.getUnit() : "-";

            alerts.add(new AlertResponse(
                    batch.getBatchId(),
                    batch.getItemId(),
                    itemName,
                    unit,
                    batch.getQuantityRemaining(),
                    batch.getExpiryDate(),
                    batch.getCostPerUnit()));
        }
        return alerts;
    }

    // ── ② FEFO Consumption Service ───────────────────────────────

    /**
     * Executes the FEFO (First Expired, First Out) deduction.
     *
     * @Transactional ensures that if ANY step fails (e.g., the DB
     *                throws an error while saving a log mid-loop), the ENTIRE
     *                transaction is rolled back so the database is never left in
     *                a partial / inconsistent state.
     *
     *                Algorithm:
     *                1. Validate the log_type string against the enum.
     *                2. Check that total available stock >= requested quantity.
     *                Throw IllegalArgumentException (→ HTTP 400) if not.
     *                3. Query batches ordered by expiry_date ASC.
     *                4. Loop through batches, deducting from each in order:
     *                - If the batch has MORE than needed → deduct all from it,
     *                done.
     *                - If the batch has LESS than needed → drain it entirely,
     *                subtract from the remaining need, continue to next batch.
     *                5. For each deduction, persist a ConsumptionLog row.
     *
     * @param request the validated request DTO from the controller
     * @throws IllegalArgumentException if log_type is invalid or stock insufficient
     */
    @Transactional
    public void consumeFefo(ConsumeRequest request) {

        // ── Step 1: Validate log_type ────────────────────────────
        LogType logType;
        try {
            // LogType.valueOf() throws IllegalArgumentException if the
            // string is not "billed" or "wastage".
            logType = LogType.valueOf(request.getLogType());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid log_type '" + request.getLogType() +
                            "'. Must be 'billed' or 'wastage'.");
        }

        // ── Step 2: Stock sufficiency check ─────────────────────
        BigDecimal totalAvailable = batchRepository.sumRemainingByItem(request.getItemId());

        // sumRemainingByItem returns null if there are no batches at all.
        if (totalAvailable == null) {
            totalAvailable = BigDecimal.ZERO;
        }

        if (totalAvailable.compareTo(request.getQuantityUsed()) < 0) {
            // compareTo returns negative if totalAvailable < quantityUsed
            throw new IllegalArgumentException(
                    "Insufficient stock. Requested: " + request.getQuantityUsed()
                            + ", Available: " + totalAvailable);
        }

        // ── Step 3: Fetch batches in FEFO order (soonest expiry first) ──
        List<Batch> batches = batchRepository.findFefoBatches(request.getItemId());

        // ── Step 4 & 5: FEFO deduction loop ──────────────────────
        // `remaining` tracks how much more we still need to deduct.
        // It starts at the full requested quantity and shrinks to 0.
        BigDecimal remaining = request.getQuantityUsed();
        LocalDate today = LocalDate.now();

        for (Batch batch : batches) {

            // If we've fully satisfied the request, stop processing.
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }

            // How much can this specific batch contribute?
            BigDecimal available = batch.getQuantityRemaining();

            // Decide the deduction amount for THIS batch:
            BigDecimal deductFromThisBatch;

            if (available.compareTo(remaining) >= 0) {
                // Case A: This batch has ENOUGH to cover all of `remaining`.
                // We take exactly what we need and will stop after this batch.
                deductFromThisBatch = remaining;
            } else {
                // Case B: This batch does NOT have enough.
                // Drain it completely and continue to the next batch.
                deductFromThisBatch = available;
            }

            // ── Update the batch's quantity_remaining in the DB ──
            batch.setQuantityRemaining(available.subtract(deductFromThisBatch));
            batchRepository.save(batch); // Hibernate issues an UPDATE statement

            // ── Write one ConsumptionLog row for this deduction ──
            ConsumptionLog log = new ConsumptionLog(
                    request.getItemId(),
                    batch.getBatchId(),
                    deductFromThisBatch,
                    today,
                    logType);
            logRepository.save(log); // Hibernate issues an INSERT statement

            // ── Reduce what we still need to deduct ─────────────
            remaining = remaining.subtract(deductFromThisBatch);
        }

        // If `remaining` is still > 0 here, there's a bug in the stock check above.
        // This should never happen in practice, but it's good practice to assert it.
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException(
                    "FEFO loop ended with unmet quantity. This indicates a data integrity issue.");
        }
    }

    // ── ③ Inventory Stats Service ────────────────────────────────

    /**
     * Returns aggregated inventory statistics for every ingredient
     * in the specified outlet.
     *
     * Each IngredientStatDTO contains the ingredient name, its unit,
     * and the total quantity remaining across ALL active batches
     * (i.e., batches where quantity_remaining > 0).
     *
     * Items with zero active batches still appear with a total of 0
     * thanks to the LEFT JOIN + COALESCE in the repository query.
     *
     * @param outletId the kitchen outlet to aggregate stats for
     * @return list of IngredientStatDTO (one per ingredient)
     */
    public List<IngredientStatDTO> getInventoryStats(Integer outletId) {

        List<Object[]> rows = batchRepository.findInventoryStatsByOutlet(outletId);
        List<IngredientStatDTO> stats = new ArrayList<>();

        for (Object[] row : rows) {
            String name = (String) row[0];
            String unit = (String) row[1];
            // Defensive cast: MySQL SUM on DECIMAL may arrive as
            // BigDecimal (Hibernate) or Double (some JDBC drivers).
            BigDecimal totalQty = (row[2] instanceof BigDecimal)
                    ? (BigDecimal) row[2]
                    : new BigDecimal(row[2].toString());
            stats.add(new IngredientStatDTO(name, totalQty, unit));
        }

        return stats;
    }

    // ── ④ Receive Shipment Service ───────────────────────────────

    /**
     * Receives a new inventory shipment (delivery) and creates a
     * new Batch record with an auto-incremented batch number.
     *
     * Steps:
     * a) Look up the Item by name and outlet. If it doesn't exist,
     * create a new Item record for this ingredient.
     * b) Query the highest existing batch_id for this item and
     * increment by 1 to get the new batch number.
     * c) Create and save the Batch entity with the provided
     * quantity, expiry date, and the calculated batch number.
     *
     * @Transactional ensures atomicity — if any step fails, the
     *                entire operation is rolled back.
     *
     * @param dto      the validated ReceiveShipmentDTO from the controller
     * @param outletId the outlet receiving the shipment
     * @return the saved Batch entity
     */
    @Transactional
    public Batch receiveShipment(ReceiveShipmentDTO dto, Integer outletId) {

        // ── Step a: Find or create the Item ──────────────────────
        Item item = itemRepository.findByNameAndOutletId(dto.getItemName(), outletId)
                .orElseGet(() -> {
                    // Ingredient doesn't exist yet — create a new one.
                    Item newItem = new Item();
                    newItem.setName(dto.getItemName());
                    newItem.setUnit(dto.getUnit());
                    newItem.setOutletId(outletId);
                    return itemRepository.save(newItem);
                });

        // ── Step b: Determine the next batch number ──────────────
        // We use the batchId (auto-incremented by the DB) as the
        // batch number. However, to provide a meaningful sequential
        // number PER item, we query the highest existing batchId for
        // this item. (Note: the actual DB batchId is global; the
        // "batch number" displayed is per-item sequential.)
        Integer maxBatchId = batchRepository.findMaxBatchIdByItemId(item.getItemId());
        int nextBatchNumber = (maxBatchId != null) ? maxBatchId + 1 : 1;

        // ── Step c: Create and save the new Batch ────────────────
        LocalDate expiryDate = LocalDate.parse(dto.getExpiryDate());
        LocalDate today = LocalDate.now();

        Batch batch = new Batch();
        batch.setItemId(item.getItemId());
        batch.setSupplierId(1); // Default supplier for now
        batch.setQuantityPurchased(dto.getQuantity());
        batch.setQuantityRemaining(dto.getQuantity()); // Starts full
        batch.setPurchaseDate(today);
        batch.setExpiryDate(expiryDate);
        
        BigDecimal totalCost = dto.getPrice() != null ? dto.getPrice() : BigDecimal.ZERO;
        BigDecimal costPerUnit = dto.getQuantity().compareTo(BigDecimal.ZERO) > 0 
                ? totalCost.divide(dto.getQuantity(), 2, java.math.RoundingMode.HALF_UP) 
                : BigDecimal.ZERO;
        batch.setCostPerUnit(costPerUnit);

        return batchRepository.save(batch);
    }

    // ── ⑤ Wastage Analytics Ledger Service ───────────────────────

    /**
     * Returns wastage logs and the total financial loss for a given
     * time period.
     *
     * Period calculation:
     *  - "monthly"   → start date = 1st of the current month
     *  - "quarterly" → start date = 1st day of the current calendar
     *                   quarter (Jan 1, Apr 1, Jul 1, or Oct 1)
     *
     * Each log entry includes the estimated loss computed as:
     *   quantity_used × cost_per_unit  (calculated in the SQL query)
     *
     * @param period   "monthly" or "quarterly"
     * @param outletId the kitchen outlet to query
     * @return WastageResponseDTO with totalLoss and list of logs
     */
    public WastageResponseDTO getWastageLogs(String period, Integer outletId) {

        // ── Calculate the start date based on the period ─────────
        LocalDate today     = LocalDate.now();
        LocalDate startDate;

        if ("quarterly".equalsIgnoreCase(period)) {
            // Determine the start month of the current calendar quarter:
            //   Jan–Mar → Jan 1,  Apr–Jun → Apr 1,
            //   Jul–Sep → Jul 1,  Oct–Dec → Oct 1
            int currentMonth  = today.getMonthValue();         // 1–12
            int quarterStart  = ((currentMonth - 1) / 3) * 3 + 1;  // 1, 4, 7, or 10
            startDate = LocalDate.of(today.getYear(), quarterStart, 1);
        } else {
            // Default to "monthly" — 1st of the current month
            startDate = today.withDayOfMonth(1);
        }

        // ── Fetch the raw rows from the repository ───────────────
        List<Object[]> rows = logRepository.findWastageLogs(outletId, startDate);

        // ── Map each row to a WastageLogDTO ──────────────────────
        List<WastageLogDTO> logs     = new ArrayList<>();
        BigDecimal          totalLoss = BigDecimal.ZERO;

        for (Object[] row : rows) {
            String     itemName       = (String) row[0];
            String     unit           = (String) row[1];

            // Defensive BigDecimal conversion (JDBC driver may return
            // BigDecimal or Double depending on the MySQL connector).
            BigDecimal quantityWasted = (row[2] instanceof BigDecimal)
                    ? (BigDecimal) row[2]
                    : new BigDecimal(row[2].toString());

            // log_date arrives as java.sql.Date from native query
            LocalDate  logDate        = ((java.sql.Date) row[3]).toLocalDate();

            BigDecimal estimatedLoss  = (row[4] instanceof BigDecimal)
                    ? (BigDecimal) row[4]
                    : new BigDecimal(row[4].toString());

            logs.add(new WastageLogDTO(itemName, unit, quantityWasted, logDate, estimatedLoss));
            totalLoss = totalLoss.add(estimatedLoss);
        }

        return new WastageResponseDTO(totalLoss, logs);
    }
}
