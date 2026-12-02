package com.diplomna.warehouse_ai.dto;

import java.math.BigDecimal;

import com.diplomna.warehouse_ai.model.Product;

public record ProductResponse(Long id, String sku, String name, String category, String brand, String packageSize,
		BigDecimal priceEur, int reorderPoint) {

	public static ProductResponse from(Product product) {
		return new ProductResponse(product.getId(), product.getSku(), product.getName(), product.getCategory(),
				product.getBrand(), product.getPackageSize(), product.getPriceEur(), product.getReorderPoint());
	}

}
