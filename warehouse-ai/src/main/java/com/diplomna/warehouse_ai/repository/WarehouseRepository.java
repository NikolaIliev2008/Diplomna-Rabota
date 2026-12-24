package com.diplomna.warehouse_ai.repository;

import java.util.List;
import java.util.Optional;

import com.diplomna.warehouse_ai.model.Warehouse;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

	Optional<Warehouse> findByCode(String code);

	List<Warehouse> findAllByOrderByCodeAsc();

	boolean existsByCode(String code);

}