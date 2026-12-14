package com.diplomna.warehouse_ai.controller;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import com.diplomna.warehouse_ai.IntegrationTest;
import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.StockMovement;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "EMPLOYEE")
class StockApiTests {

	private static final Instant MONDAY = Instant.parse("2026-11-23T09:00:00Z");
	private static final String MILK_IN_SOFIA = "/api/warehouses/SOF/products/P-001";

	@Autowired
	MockMvc mvc;

	@Autowired
	WarehouseRepository warehouses;

	@Autowired
	ProductRepository products;

	@Autowired
	SupplierProductRepository offers;

	@Autowired
	StockMovementRepository movements;

	@BeforeEach
	void createStock() {
		offers.deleteAllInBatch();
		products.deleteAllInBatch();
		warehouses.deleteAllInBatch();

		Warehouse sofia = warehouses.save(new Warehouse("SOF", "Sofia Warehouse"));
		Product milk = products.save(new Product("P-001", "Fresh Milk Alpha 1 l", "Dairy", "Alpha", "1 l",
				new BigDecimal("1.90"), 10));
		movements.save(new StockMovement(sofia, milk, 50, MovementType.RECEIPT, MONDAY, "Delivery"));
		movements.save(new StockMovement(sofia, milk, -3, MovementType.SALE, MONDAY.plus(Duration.ofHours(2)), null));
		movements.save(new StockMovement(sofia, milk, -2, MovementType.ADJUSTMENT, MONDAY.plus(Duration.ofDays(1)), "Count"));
	}

	@Test
	void returnsCurrentStock() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/stock"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.warehouseCode").value("SOF"))
				.andExpect(jsonPath("$.sku").value("P-001"))
				.andExpect(jsonPath("$.quantity").value(45));
	}

	@Test
	void returnsStockAtAPastMoment() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/stock").param("at", "2026-11-23T12:00:00Z"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(47))
				.andExpect(jsonPath("$.at").value("2026-11-23T12:00:00Z"));
	}

	@Test
	void sameMomentInAnotherTimeZoneGivesTheSameStock() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/stock").param("at", "2026-11-23T14:00:00+02:00"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(47))
				.andExpect(jsonPath("$.at").value("2026-11-23T12:00:00Z"));
	}

	@Test
	void timeZoneChangesWhichMomentIsMeant() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/stock").param("at", "2026-11-23T10:00:00+02:00"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantity").value(0));
	}

	@Test
	void momentWithoutTimeZoneIsRejected() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/stock").param("at", "2026-11-23T12:00"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void movementTimesAreSentInUtc() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/movements"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[2].occurredAt").value("2026-11-23T09:00:00Z"));
	}

	@Test
	void listsMovementsNewestFirstOnePageAtATime() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/movements").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[*].type", contains("ADJUSTMENT", "SALE")))
				.andExpect(jsonPath("$.items[*].quantity", contains(-2, -3)))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.totalItems").value(3))
				.andExpect(jsonPath("$.totalPages").value(2));

		mvc.perform(get(MILK_IN_SOFIA + "/movements").param("size", "2").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[*].type", contains("RECEIPT")));
	}

	@Test
	void movementsUseFiftyPerPageByDefault() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/movements"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.size").value(50))
				.andExpect(jsonPath("$.items.length()").value(3));
	}

	@Test
	void invalidPageRequestsAreRejected() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/movements").param("size", "201")).andExpect(status().isBadRequest());
		mvc.perform(get(MILK_IN_SOFIA + "/movements").param("size", "0")).andExpect(status().isBadRequest());
		mvc.perform(get(MILK_IN_SOFIA + "/movements").param("page", "-1")).andExpect(status().isBadRequest());
	}

	@Test
	void unknownWarehouseReturnsNotFound() throws Exception {
		mvc.perform(get("/api/warehouses/XXX/products/P-001/stock"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Warehouse XXX does not exist"));
	}

	@Test
	void unknownProductReturnsNotFound() throws Exception {
		mvc.perform(get("/api/warehouses/SOF/products/P-999/movements"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Product P-999 does not exist"));
	}

	@Test
	void inventoryListsEveryProductOfOneWarehouse() throws Exception {
		Warehouse plovdiv = warehouses.save(new Warehouse("PLD", "Plovdiv Warehouse"));
		Product milk = products.findBySku("P-001").orElseThrow();
		movements.save(new StockMovement(plovdiv, milk, 100, MovementType.RECEIPT, MONDAY, null));
		products.save(new Product("P-002", "Coffee Beta 250 g", "Drinks", "Beta", "250 g", new BigDecimal("4.50"), 5));

		mvc.perform(get("/api/warehouses/SOF/stock"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].sku", contains("P-001", "P-002")))
				.andExpect(jsonPath("$[*].quantity", contains(45, 0)))
				.andExpect(jsonPath("$[0].reorderPoint").value(10))
				.andExpect(jsonPath("$[0].name").value("Fresh Milk Alpha 1 l"));
	}

	@Test
	void inventoryOfUnknownWarehouseReturnsNotFound() throws Exception {
		mvc.perform(get("/api/warehouses/XXX/stock")).andExpect(status().isNotFound());
	}

	@Test
	void invalidMomentReturnsBadRequest() throws Exception {
		mvc.perform(get(MILK_IN_SOFIA + "/stock").param("at", "yesterday"))
				.andExpect(status().isBadRequest());
	}

}
