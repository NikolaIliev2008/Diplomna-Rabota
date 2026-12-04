package com.diplomna.warehouse_ai.controller;

import java.util.List;

import com.diplomna.warehouse_ai.dto.ProductResponse;
import com.diplomna.warehouse_ai.dto.SupplierOfferResponse;
import com.diplomna.warehouse_ai.dto.WarehouseResponse;
import com.diplomna.warehouse_ai.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Catalog")
public class CatalogController {

	private final CatalogService catalogService;

	@GetMapping("/warehouses")
	@Operation(summary = "List all warehouses")
	public List<WarehouseResponse> warehouses() {
		return catalogService.findAllWarehouses();
	}

	@GetMapping("/products")
	@Operation(summary = "List all products")
	public List<ProductResponse> products() {
		return catalogService.findAllProducts();
	}

	@GetMapping("/products/{sku}")
	@Operation(summary = "Get one product by its SKU")
	public ProductResponse product(@PathVariable String sku) {
		return catalogService.findProduct(sku);
	}

	@GetMapping("/products/{sku}/offers")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	@Operation(summary = "List supplier offers for a product, cheapest first; only ADMIN and MANAGER")
	public List<SupplierOfferResponse> offers(@PathVariable String sku) {
		return catalogService.findOffers(sku);
	}

}
