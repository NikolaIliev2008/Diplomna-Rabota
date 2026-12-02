package com.diplomna.warehouse_ai.service;

import java.util.List;

import com.diplomna.warehouse_ai.dto.ProductResponse;
import com.diplomna.warehouse_ai.dto.SupplierOfferResponse;
import com.diplomna.warehouse_ai.dto.WarehouseResponse;
import com.diplomna.warehouse_ai.exception.ResourceNotFoundException;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

	private final WarehouseRepository warehouses;
	private final ProductRepository products;
	private final SupplierProductRepository offers;

	public List<WarehouseResponse> findAllWarehouses() {
		return warehouses.findAllByOrderByCodeAsc().stream().map(WarehouseResponse::from).toList();
	}

	public List<ProductResponse> findAllProducts() {
		return products.findAllByOrderBySkuAsc().stream().map(ProductResponse::from).toList();
	}

	public ProductResponse findProduct(String sku) {
		return ProductResponse.from(requireProduct(sku));
	}

	public List<SupplierOfferResponse> findOffers(String sku) {
		Product product = requireProduct(sku);
		return offers.findByProductIdOrderByCostEurAsc(product.getId()).stream()
				.map(SupplierOfferResponse::from)
				.toList();
	}

	public Warehouse requireWarehouse(String code) {
		return warehouses.findByCode(code)
				.orElseThrow(() -> new ResourceNotFoundException("Warehouse " + code + " does not exist"));
	}

	public Product requireProduct(String sku) {
		return products.findBySku(sku)
				.orElseThrow(() -> new ResourceNotFoundException("Product " + sku + " does not exist"));
	}

}
