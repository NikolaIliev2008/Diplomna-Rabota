package com.diplomna.warehouse_ai.repository;

import com.diplomna.warehouse_ai.model.Supplier;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
}
