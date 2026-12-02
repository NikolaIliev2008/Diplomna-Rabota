package com.diplomna.warehouse_ai.repository;

import java.util.List;

import com.diplomna.warehouse_ai.model.SupplierProduct;
import com.diplomna.warehouse_ai.model.SupplierProductId;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierProductRepository extends JpaRepository<SupplierProduct, SupplierProductId> {

	@EntityGraph(attributePaths = "supplier")
	List<SupplierProduct> findByProductIdOrderByCostEurAsc(Long productId);

}
