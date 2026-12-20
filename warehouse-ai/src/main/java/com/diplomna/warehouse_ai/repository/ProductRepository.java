package com.diplomna.warehouse_ai.repository;

import java.util.List;
import java.util.Optional;

import com.diplomna.warehouse_ai.model.Product;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ProductRepository extends JpaRepository<Product, Long> {

	Optional<Product> findBySku(String sku);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Product> findForUpdateBySku(String sku);

	List<Product> findAllByOrderBySkuAsc();

	boolean existsBySku(String sku);

}