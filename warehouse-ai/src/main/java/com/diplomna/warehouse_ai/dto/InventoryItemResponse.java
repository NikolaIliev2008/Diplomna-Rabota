package com.diplomna.warehouse_ai.dto;

public record InventoryItemResponse(String sku, String name, String category, String brand, String packageSize,
		int reorderPoint, long quantity) {
}
