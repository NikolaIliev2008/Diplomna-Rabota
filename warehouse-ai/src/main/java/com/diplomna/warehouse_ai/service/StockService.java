package com.diplomna.warehouse_ai.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import com.diplomna.warehouse_ai.dto.AdjustmentRequest;
import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.dto.PageResponse;
import com.diplomna.warehouse_ai.dto.RecordedMovementResponse;
import com.diplomna.warehouse_ai.dto.StockChangeRequest;
import com.diplomna.warehouse_ai.dto.StockLevelResponse;
import com.diplomna.warehouse_ai.dto.StockMovementResponse;
import com.diplomna.warehouse_ai.exception.ConflictException;
import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.StockMovement;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockService {

	private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, StockMovement::getOccurredAt,
			StockMovement::getId);

	private final CatalogService catalog;
	private final StockMovementRepository movements;
	private final Clock clock;

	public List<InventoryItemResponse> findInventory(String warehouseCode) {
		return movements.inventoryOf(catalog.requireWarehouse(warehouseCode).getId());
	}

	public StockLevelResponse findStockLevel(String warehouseCode, String sku, Instant at) {
		Warehouse warehouse = catalog.requireWarehouse(warehouseCode);
		Product product = catalog.requireProduct(sku);
		long quantity = at == null
				? movements.stockOf(warehouse.getId(), product.getId())
				: movements.stockAt(warehouse.getId(), product.getId(), at);
		return new StockLevelResponse(warehouse.getCode(), product.getSku(), quantity, at);
	}

	public PageResponse<StockMovementResponse> findMovements(String warehouseCode, String sku, int page, int size) {
		Warehouse warehouse = catalog.requireWarehouse(warehouseCode);
		Product product = catalog.requireProduct(sku);
		return PageResponse.from(movements.findByWarehouseIdAndProductId(warehouse.getId(), product.getId(),
				PageRequest.of(page, size, NEWEST_FIRST)), StockMovementResponse::from);
	}

	@Transactional
	public RecordedMovementResponse recordReceipt(String warehouseCode, String sku, StockChangeRequest request) {
		return record(warehouseCode, sku, MovementType.RECEIPT, request.quantity(), request.note());
	}

	@Transactional
	public RecordedMovementResponse recordSale(String warehouseCode, String sku, StockChangeRequest request) {
		return record(warehouseCode, sku, MovementType.SALE, -request.quantity(), request.note());
	}

	@Transactional
	public RecordedMovementResponse recordAdjustment(String warehouseCode, String sku, AdjustmentRequest request) {
		return record(warehouseCode, sku, MovementType.ADJUSTMENT, request.quantity(), request.reason());
	}

	private RecordedMovementResponse record(String warehouseCode, String sku, MovementType type, int quantity,
			String note) {
		Warehouse warehouse = catalog.requireWarehouse(warehouseCode);
		Product product = catalog.lockProduct(sku);
		long stock = movements.stockOf(warehouse.getId(), product.getId());
		long stockAfter = stock + quantity;
		if (stockAfter < 0) {
			throw new ConflictException("Not enough stock of " + sku + " in " + warehouseCode + ": " + stock
					+ " available, " + -quantity + " requested");
		}
		StockMovement movement = movements.save(new StockMovement(warehouse, product, quantity, type,
				Instant.now(clock), note == null || note.isBlank() ? null : note.strip()));
		return RecordedMovementResponse.from(movement, stockAfter);
	}

}
