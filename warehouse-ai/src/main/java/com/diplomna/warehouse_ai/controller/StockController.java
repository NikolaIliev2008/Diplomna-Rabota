package com.diplomna.warehouse_ai.controller;

import java.time.LocalDateTime;
import java.util.List;

import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.dto.PageResponse;
import com.diplomna.warehouse_ai.dto.StockLevelResponse;
import com.diplomna.warehouse_ai.dto.StockMovementResponse;
import com.diplomna.warehouse_ai.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/warehouses/{warehouseCode}")
@RequiredArgsConstructor
@Tag(name = "Stock")
public class StockController {

	private final StockService stockService;

	@GetMapping("/stock")
	@Operation(summary = "List every product with its current stock in a warehouse, sorted by SKU")
	public List<InventoryItemResponse> inventory(@PathVariable String warehouseCode) {
		return stockService.findInventory(warehouseCode);
	}

	@GetMapping("/products/{sku}/stock")
	@Operation(summary = "Get the stock of a product in a warehouse, now or at a past moment")
	public StockLevelResponse stock(@PathVariable String warehouseCode, @PathVariable String sku,
			@Parameter(description = "Optional moment, for example 2026-11-23T12:00")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime at) {
		return stockService.findStockLevel(warehouseCode, sku, at);
	}

	@GetMapping("/products/{sku}/movements")
	@Operation(summary = "List the stock movements of a product in a warehouse, newest first, one page at a time")
	public PageResponse<StockMovementResponse> movements(@PathVariable String warehouseCode, @PathVariable String sku,
			@Parameter(description = "Page number, starting from 0") @RequestParam(defaultValue = "0") @Min(0) int page,
			@Parameter(description = "Movements per page, at most 200") @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
		return stockService.findMovements(warehouseCode, sku, page, size);
	}

}
