package com.diplomna.warehouse_ai.controller;

import java.math.BigDecimal;

import com.diplomna.warehouse_ai.IntegrationTest;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.Supplier;
import com.diplomna.warehouse_ai.model.SupplierProduct;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "EMPLOYEE")
class CatalogApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	WarehouseRepository warehouses;

	@Autowired
	SupplierRepository suppliers;

	@Autowired
	ProductRepository products;

	@Autowired
	SupplierProductRepository offers;

	Product milk;

	@BeforeEach
	void createCatalog() {
		offers.deleteAllInBatch();
		products.deleteAllInBatch();
		suppliers.deleteAllInBatch();
		warehouses.deleteAllInBatch();

		warehouses.save(new Warehouse("SOF", "Sofia Warehouse"));
		warehouses.save(new Warehouse("PLD", "Plovdiv Warehouse"));
		products.save(new Product("P-002", "Coffee Beta 250 g", "Drinks", "Beta", "250 g", new BigDecimal("4.50"), 5));
		milk = products.save(new Product("P-001", "Fresh Milk Alpha 1 l", "Dairy", "Alpha", "1 l",
				new BigDecimal("1.90"), 10));
		Supplier north = suppliers.save(new Supplier("North Supplies", 2));
		Supplier south = suppliers.save(new Supplier("South Supplies", 3));
		offers.save(new SupplierProduct(north, milk, new BigDecimal("1.30")));
		offers.save(new SupplierProduct(south, milk, new BigDecimal("1.10")));
	}

	@Test
	void listsWarehousesSortedByCode() throws Exception {
		mvc.perform(get("/api/warehouses"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].code", contains("PLD", "SOF")));
	}

	@Test
	void listsProductsSortedBySku() throws Exception {
		mvc.perform(get("/api/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].sku", contains("P-001", "P-002")));
	}

	@Test
	void returnsOneProduct() throws Exception {
		mvc.perform(get("/api/products/P-001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Fresh Milk Alpha 1 l"))
				.andExpect(jsonPath("$.priceEur").value(1.90))
				.andExpect(jsonPath("$.reorderPoint").value(10));
	}

	@Test
	void unknownProductReturnsNotFoundProblem() throws Exception {
		mvc.perform(get("/api/products/P-999"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Resource not found"))
				.andExpect(jsonPath("$.detail").value("Product P-999 does not exist"));
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void listsOffersCheapestFirst() throws Exception {
		mvc.perform(get("/api/products/P-001/offers"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].supplierName", contains("South Supplies", "North Supplies")))
				.andExpect(jsonPath("$[0].costEur").value(1.10));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void offersForUnknownProductReturnNotFound() throws Exception {
		mvc.perform(get("/api/products/P-999/offers")).andExpect(status().isNotFound());
	}

	@Test
	void employeeCannotSeeSupplierCosts() throws Exception {
		mvc.perform(get("/api/products/P-001/offers")).andExpect(status().isForbidden());
	}

	@Test
	@WithAnonymousUser
	void anonymousUserIsRejected() throws Exception {
		mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
	}

}
