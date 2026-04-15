package com.fefo.controller;

import com.fefo.dto.AlertResponse;
import com.fefo.dto.ConsumeRequest;
import com.fefo.dto.IngredientStatDTO;
import com.fefo.dto.ReceiveShipmentDTO;
import com.fefo.dto.WastageResponseDTO;
import com.fefo.entity.Batch;
import com.fefo.entity.Item;
import com.fefo.entity.User;
import com.fefo.repository.ItemRepository;
import com.fefo.repository.UserRepository;
import com.fefo.service.ConsumptionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * ApiController
 * ─────────────────────────────────────────────────────────────────
 * Exposes REST endpoints consumed by the Vanilla JS frontend.
 *
 * @RestController  = @Controller + @ResponseBody on every method.
 *   Every return value is automatically serialised to JSON by
 *   Jackson (included with spring-boot-starter-web).
 *
 * @RequestMapping("/api") prefixes all endpoint paths with /api.
 *
 * @CrossOrigin("*") allows the browser to call these endpoints
 *   from any origin — useful during development when the frontend
 *   and backend might run on different ports.  In production you
 *   would restrict this to your actual domain.
 *
 * Multi-tenancy: Every endpoint resolves the authenticated user's
 * outlet_id from the session, ensuring users can only access their
 * own data. The frontend no longer needs to send an outlet_id.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ApiController {

    private final ConsumptionService consumptionService;
    private final ItemRepository     itemRepository;
    private final UserRepository     userRepository;

    /** Constructor injection — makes unit testing straightforward. */
    public ApiController(ConsumptionService consumptionService,
                         ItemRepository itemRepository,
                         UserRepository userRepository) {
        this.consumptionService = consumptionService;
        this.itemRepository     = itemRepository;
        this.userRepository     = userRepository;
    }

    // ── Helper: resolve outlet ID from session ──────────────────
    /**
     * Looks up the fully-hydrated User entity from the authenticated
     * session principal and returns their outlet_id.
     *
     * This is the single source of truth for multi-tenancy — every
     * endpoint uses this method instead of trusting a client-provided
     * outlet_id parameter.
     */
    private Integer resolveOutletId(UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Authenticated user not found in DB."));
        return user.getOutletId();
    }

    // ── ① GET /api/alerts/{outlet_id} ───────────────────────────
    /**
     * Returns a JSON array of items/batches expiring within 48 hours
     * for the authenticated user's outlet.
     *
     * The {outlet_id} path variable is kept for backward-compatibility
     * but is overridden by the session's outlet_id for security.
     *
     * @param outletId path variable from the URL (ignored — resolved from session)
     */
    @GetMapping("/alerts/{outlet_id}")
    public ResponseEntity<List<AlertResponse>> getAlerts(
            @PathVariable("outlet_id") Integer outletId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer secureOutletId = resolveOutletId(userDetails);
        List<AlertResponse> alerts = consumptionService.getAlerts(secureOutletId);
        return ResponseEntity.ok(alerts);
    }

    // ── ② POST /api/consume ──────────────────────────────────────
    /**
     * Executes the FEFO consumption algorithm.
     *
     * The outlet_id in the request body is overridden by the session's
     * outlet_id to prevent cross-tenant data manipulation.
     */
    @PostMapping("/consume")
    public ResponseEntity<Map<String, String>> consume(
            @Valid @RequestBody ConsumeRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        // Override client-provided outlet_id with the session's value
        Integer secureOutletId = resolveOutletId(userDetails);
        request.setOutletId(secureOutletId);

        try {
            consumptionService.consumeFefo(request);
            return ResponseEntity.ok(
                    Map.of("message", "Consumption logged successfully via FEFO."));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    // ── ③ GET /api/items/{outlet_id} ────────────────────────────
    /**
     * Returns items for the authenticated user's outlet.
     *
     * @param outletId path variable (ignored — resolved from session)
     */
    @GetMapping("/items/{outlet_id}")
    public ResponseEntity<List<Item>> getItemsByOutlet(
            @PathVariable("outlet_id") Integer outletId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer secureOutletId = resolveOutletId(userDetails);
        List<Item> items = itemRepository.findByOutletId(secureOutletId);
        return ResponseEntity.ok(items);
    }

    // ── ④ GET /api/inventory/stats/{outlet_id} ───────────────────
    /**
     * Returns aggregated inventory statistics for the authenticated
     * user's outlet.
     *
     * @param outletId path variable (ignored — resolved from session)
     */
    @GetMapping("/inventory/stats/{outlet_id}")
    public ResponseEntity<List<IngredientStatDTO>> getInventoryStats(
            @PathVariable("outlet_id") Integer outletId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer secureOutletId = resolveOutletId(userDetails);
        List<IngredientStatDTO> stats = consumptionService.getInventoryStats(secureOutletId);
        return ResponseEntity.ok(stats);
    }

    // ── ⑤ POST /api/inventory/receive ────────────────────────────
    /**
     * Receives a new inventory shipment for the authenticated user's outlet.
     */
    @PostMapping("/inventory/receive")
    public ResponseEntity<Map<String, Object>> receiveShipment(
            @Valid @RequestBody ReceiveShipmentDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer secureOutletId = resolveOutletId(userDetails);

        try {
            Batch savedBatch = consumptionService.receiveShipment(dto, secureOutletId);

            return ResponseEntity.ok(Map.of(
                    "message", "Shipment received successfully! Batch #" + savedBatch.getBatchId(),
                    "batchId", savedBatch.getBatchId()
            ));

        } catch (Exception ex) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    // ── ⑥ GET /api/inventory/wastage ─────────────────────────────
    /**
     * Returns wastage logs and total financial loss for the
     * authenticated user's outlet.
     */
    @GetMapping("/inventory/wastage")
    public ResponseEntity<WastageResponseDTO> getWastageLedger(
            @RequestParam(defaultValue = "monthly") String period,
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer secureOutletId = resolveOutletId(userDetails);
        WastageResponseDTO response = consumptionService.getWastageLogs(period, secureOutletId);
        return ResponseEntity.ok(response);
    }
}
