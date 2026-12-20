package com.diplomna.warehouse_ai.controller;

import java.net.URI;
import java.util.List;

import com.diplomna.warehouse_ai.dto.CreateProductRequest;
import com.diplomna.warehouse_ai.dto.CreateSupplierRequest;
import com.diplomna.warehouse_ai.dto.CreateWarehouseRequest;
import com.diplomna.warehouse_ai.dto.ProductResponse;
import com.diplomna.warehouse_ai.dto.SupplierOfferResponse;
import com.diplomna.warehouse_ai.dto.SupplierResponse;
import com.diplomna.warehouse_ai.dto.WarehouseResponse;
import com.diplomna.warehouse_ai.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

	@PostMapping("/warehouses")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Create a warehouse; only ADMIN")
	public WarehouseResponse createWarehouse(@Valid @RequestBody CreateWarehouseRequest request) {
		return catalogService.createWarehouse(request);
	}

	@GetMapping("/products")
	@Operation(summary = "List all products")
	public List<ProductResponse> products() {
		return catalogService.findAllProducts();
	}

	@PostMapping("/products")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	@Operation(summary = "Create a product; only ADMIN and MANAGER")
	public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
		ProductResponse product = catalogService.createProduct(request);
		return ResponseEntity.created(URI.create("/api/products/" + product.sku())).body(product);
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

	@GetMapping("/suppliers")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	@Operation(summary = "List all suppliers; only ADMIN and MANAGER")
	public List<SupplierResponse> suppliers() {
		return catalogService.findAllSuppliers();
	}

	@PostMapping("/suppliers")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	@Operation(summary = "Create a supplier; only ADMIN and MANAGER")
	public SupplierResponse createSupplier(@Valid @RequestBody CreateSupplierRequest request) {
		return catalogService.createSupplier(request);
	}

}
