package com.diplomna.warehouse_ai.service;

import java.time.LocalDateTime;
import java.util.List;

import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.dto.StockLevelResponse;
import com.diplomna.warehouse_ai.dto.StockMovementResponse;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockService {

	private final CatalogService catalog;
	private final StockMovementRepository movements;

	public List<InventoryItemResponse> findInventory(String warehouseCode) {
		return movements.inventoryOf(catalog.requireWarehouse(warehouseCode).getId());
	}

	public StockLevelResponse findStockLevel(String warehouseCode, String sku, LocalDateTime at) {
		Warehouse warehouse = catalog.requireWarehouse(warehouseCode);
		Product product = catalog.requireProduct(sku);
		long quantity = at == null
				? movements.stockOf(warehouse.getId(), product.getId())
				: movements.stockAt(warehouse.getId(), product.getId(), at);
		return new StockLevelResponse(warehouse.getCode(), product.getSku(), quantity, at);
	}

	public List<StockMovementResponse> findMovements(String warehouseCode, String sku) {
		Warehouse warehouse = catalog.requireWarehouse(warehouseCode);
		Product product = catalog.requireProduct(sku);
		return movements.findByWarehouseIdAndProductIdOrderByOccurredAtAscIdAsc(warehouse.getId(), product.getId())
				.stream()
				.map(StockMovementResponse::from)
				.toList();
	}

}
