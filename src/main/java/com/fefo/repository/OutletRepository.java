package com.fefo.repository;

import com.fefo.entity.Outlet;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * OutletRepository
 * ─────────────────────────────────────────────────────────────────
 * Spring Data JPA repository for the {@code outlets} table.
 *
 * JpaRepository provides standard CRUD operations (save, findById,
 * findAll, delete) out of the box.
 */
public interface OutletRepository extends JpaRepository<Outlet, Integer> {
    // No custom queries needed — save() and findById() are sufficient.
}
