package com.diplomna.warehouse_ai.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.model.StockMovement;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

	@Query("""
			select coalesce(sum(m.quantity), 0) from StockMovement m
			where m.warehouse.id = :warehouseId and m.product.id = :productId
			""")
	long stockOf(Long warehouseId, Long productId);

	@Query("""
			select coalesce(sum(m.quantity), 0) from StockMovement m
			where m.warehouse.id = :warehouseId and m.product.id = :productId and m.occurredAt <= :moment
			""")
	long stockAt(Long warehouseId, Long productId, LocalDateTime moment);

	@Query("""
			select new com.diplomna.warehouse_ai.dto.InventoryItemResponse(
				p.sku, p.name, p.category, p.brand, p.packageSize, p.reorderPoint, coalesce(sum(m.quantity), 0))
			from Product p
			left join StockMovement m on m.product = p and m.warehouse.id = :warehouseId
			group by p.id, p.sku, p.name, p.category, p.brand, p.packageSize, p.reorderPoint
			order by p.sku
			""")
	List<InventoryItemResponse> inventoryOf(Long warehouseId);

	Page<StockMovement> findByWarehouseIdAndProductId(Long warehouseId, Long productId, Pageable pageable);

}
