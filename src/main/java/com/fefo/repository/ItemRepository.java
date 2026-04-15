package com.fefo.repository;

import com.fefo.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * ItemRepository
 * ─────────────────────────────────────────────────────────────────
 * Used by the frontend to populate the "Item" dropdown on page load.
 * Spring Data JPA auto-implements findByOutletId based on the method
 * name convention (find + By + FieldName).
 */
@Repository
public interface ItemRepository extends JpaRepository<Item, Integer> {

    /**
     * Returns all items that belong to a specific outlet.
     * Spring Data JPA derives the SQL automatically:
     *   SELECT * FROM items WHERE outlet_id = ?
     *
     * @param outletId the outlet whose items to fetch
     * @return list of items for dropdown population
     */
    List<Item> findByOutletId(Integer outletId);

    /**
     * Finds an item by its exact name and outlet ID.
     * Used by the Receive Shipment feature to check whether the
     * ingredient already exists before creating a new one.
     *
     * Spring Data JPA derives the SQL automatically:
     *   SELECT * FROM items WHERE name = ? AND outlet_id = ?
     *
     * @param name     the ingredient name (case-sensitive)
     * @param outletId the outlet to search within
     * @return Optional containing the item, or empty if not found
     */
    Optional<Item> findByNameAndOutletId(String name, Integer outletId);
}
