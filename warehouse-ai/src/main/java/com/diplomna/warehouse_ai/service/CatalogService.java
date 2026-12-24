package com.diplomna.warehouse_ai.service;

import java.util.List;

import com.diplomna.warehouse_ai.dto.CreateProductRequest;
import com.diplomna.warehouse_ai.dto.CreateSupplierRequest;
import com.diplomna.warehouse_ai.dto.CreateWarehouseRequest;
import com.diplomna.warehouse_ai.dto.ProductResponse;
import com.diplomna.warehouse_ai.dto.SupplierOfferResponse;
import com.diplomna.warehouse_ai.dto.SupplierResponse;
import com.diplomna.warehouse_ai.dto.WarehouseResponse;
import com.diplomna.warehouse_ai.exception.ConflictException;
import com.diplomna.warehouse_ai.exception.ResourceNotFoundException;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.Supplier;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

	private final WarehouseRepository warehouses;
	private final ProductRepository products;
	private final SupplierRepository suppliers;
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

	public List<SupplierResponse> findAllSuppliers() {
		return suppliers.findAllByOrderByNameAsc().stream().map(SupplierResponse::from).toList();
	}

	public List<SupplierOfferResponse> findOffers(String sku) {
		Product product = requireProduct(sku);
		return offers.findByProductIdOrderByCostEurAsc(product.getId()).stream()
				.map(SupplierOfferResponse::from)
				.toList();
	}

	@Transactional
	public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
		String conflict = "Warehouse " + request.code() + " already exists";
		if (warehouses.existsByCode(request.code())) {
			throw new ConflictException(conflict);
		}
		return WarehouseResponse.from(saveUnique(warehouses, new Warehouse(request.code(), request.name().strip()),
				conflict));
	}

	@Transactional
	public ProductResponse createProduct(CreateProductRequest request) {
		String conflict = "Product " + request.sku() + " already exists";
		if (products.existsBySku(request.sku())) {
			throw new ConflictException(conflict);
		}
		Product product = new Product(request.sku(), request.name().strip(), request.category().strip(),
				request.brand().strip(), request.packageSize().strip(), request.priceEur(), request.reorderPoint());
		return ProductResponse.from(saveUnique(products, product, conflict));
	}

	@Transactional
	public SupplierResponse createSupplier(CreateSupplierRequest request) {
		String name = request.name().strip();
		String conflict = "Supplier " + name + " already exists";
		if (suppliers.existsByName(name)) {
			throw new ConflictException(conflict);
		}
		return SupplierResponse.from(saveUnique(suppliers, new Supplier(name, request.leadTimeDays()), conflict));
	}

	public Warehouse requireWarehouse(String code) {
		return warehouses.findByCode(code)
				.orElseThrow(() -> new ResourceNotFoundException("Warehouse " + code + " does not exist"));
	}

	public Product requireProduct(String sku) {
		return products.findBySku(sku).orElseThrow(() -> productNotFound(sku));
	}

	public Product lockProduct(String sku) {
		return products.findForUpdateBySku(sku).orElseThrow(() -> productNotFound(sku));
	}

	private static ResourceNotFoundException productNotFound(String sku) {
		return new ResourceNotFoundException("Product " + sku + " does not exist");
	}

	private static <T> T saveUnique(JpaRepository<T, Long> repository, T entity, String conflictMessage) {
		try {
			return repository.saveAndFlush(entity);
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException(conflictMessage);
		}
	}

}
