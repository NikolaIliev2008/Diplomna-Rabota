package com.diplomna.warehouse_ai.repository;

import java.util.List;
import java.util.Optional;

import com.diplomna.warehouse_ai.model.Product;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

	Optional<Product> findBySku(String sku);

	List<Product> findAllByOrderBySkuAsc();

}
