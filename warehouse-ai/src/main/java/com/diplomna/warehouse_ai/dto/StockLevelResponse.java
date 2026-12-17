package com.diplomna.warehouse_ai.dto;

import java.time.Instant;

public record StockLevelResponse(String warehouseCode, String sku, long quantity, Instant at) {
}
