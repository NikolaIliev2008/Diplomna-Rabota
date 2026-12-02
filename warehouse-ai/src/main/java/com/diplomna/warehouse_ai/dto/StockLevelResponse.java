package com.diplomna.warehouse_ai.dto;

import java.time.LocalDateTime;

public record StockLevelResponse(String warehouseCode, String sku, long quantity, LocalDateTime at) {
}
