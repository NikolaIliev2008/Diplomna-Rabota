package com.diplomna.warehouse_ai.controller;

import java.math.BigDecimal;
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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "EMPLOYEE")
class StockChangeApiTests {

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

	Warehouse sofia;
	Product milk;

	@BeforeEach
	void createStock() {
		offers.deleteAllInBatch();
		products.deleteAllInBatch();
		warehouses.deleteAllInBatch();
		sofia = warehouses.save(new Warehouse("SOF", "Sofia Warehouse"));
		milk = products.save(new Product("P-001", "Fresh Milk Alpha 1 l", "Dairy", "Alpha", "1 l",
				new BigDecimal("1.90"), 10));
		movements.save(new StockMovement(sofia, milk, 10, MovementType.RECEIPT,
				Instant.parse("2026-11-23T09:00:00Z"), "Opening delivery"));
	}

	@Test
	void employeeRecordsAReceipt() throws Exception {
		send("/receipts", "{\"quantity\": 24, \"note\": \"  Delivery from North  \"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.type").value("RECEIPT"))
				.andExpect(jsonPath("$.quantity").value(24))
				.andExpect(jsonPath("$.note").value("Delivery from North"))
				.andExpect(jsonPath("$.occurredAt").isNotEmpty())
				.andExpect(jsonPath("$.stockAfter").value(34));

		assertThat(stock()).isEqualTo(34);
	}

	@Test
	void saleIsStoredAsANegativeMovement() throws Exception {
		send("/sales", "{\"quantity\": 4}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.type").value("SALE"))
				.andExpect(jsonPath("$.quantity").value(-4))
				.andExpect(jsonPath("$.note").doesNotExist())
				.andExpect(jsonPath("$.stockAfter").value(6));

		assertThat(stock()).isEqualTo(6);
	}

	@Test
	void sellingTheLastItemLeavesZero() throws Exception {
		send("/sales", "{\"quantity\": 10}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.stockAfter").value(0));
	}

	@Test
	void saleLargerThanTheStockIsRejected() throws Exception {
		long movementsBefore = movements.count();

		send("/sales", "{\"quantity\": 11}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Not enough stock of P-001 in SOF: 10 available, 11 requested"));

		assertThat(stock()).isEqualTo(10);
		assertThat(movements.count()).isEqualTo(movementsBefore);
	}

	@Test
	void quantityMustBeAPositiveNumber() throws Exception {
		send("/sales", "{\"quantity\": 0}").andExpect(status().isBadRequest());
		send("/sales", "{\"quantity\": -3}").andExpect(status().isBadRequest());
		send("/receipts", "{\"quantity\": 100001}").andExpect(status().isBadRequest());
		send("/receipts", "{}").andExpect(status().isBadRequest());

		assertThat(stock()).isEqualTo(10);
	}

	@Test
	void noteCannotBeLongerThan200Characters() throws Exception {
		send("/receipts", "{\"quantity\": 1, \"note\": \"" + "x".repeat(201) + "\"}")
				.andExpect(status().isBadRequest());
	}

	@Test
	void employeeCannotAdjustStock() throws Exception {
		send("/adjustments", "{\"quantity\": -2, \"reason\": \"Damaged\"}").andExpect(status().isForbidden());

		assertThat(stock()).isEqualTo(10);
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void managerAdjustsStockWithAReason() throws Exception {
		send("/adjustments", "{\"quantity\": -2, \"reason\": \"Two bottles damaged\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.type").value("ADJUSTMENT"))
				.andExpect(jsonPath("$.quantity").value(-2))
				.andExpect(jsonPath("$.note").value("Two bottles damaged"))
				.andExpect(jsonPath("$.stockAfter").value(8));

		send("/adjustments", "{\"quantity\": 3, \"reason\": \"Found during count\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.stockAfter").value(11));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void adjustmentNeedsAReasonAndAQuantityOtherThanZero() throws Exception {
		send("/adjustments", "{\"quantity\": -2}").andExpect(status().isBadRequest());
		send("/adjustments", "{\"quantity\": -2, \"reason\": \"   \"}").andExpect(status().isBadRequest());
		send("/adjustments", "{\"quantity\": 0, \"reason\": \"Count\"}").andExpect(status().isBadRequest());

		assertThat(stock()).isEqualTo(10);
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void adjustmentCannotMakeStockNegative() throws Exception {
		send("/adjustments", "{\"quantity\": -11, \"reason\": \"Count\"}")
				.andExpect(status().isConflict());

		assertThat(stock()).isEqualTo(10);
	}

	@Test
	void unknownWarehouseOrProductReturnsNotFound() throws Exception {
		mvc.perform(post("/api/warehouses/XXX/products/P-001/receipts").with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
				.andExpect(status().isNotFound());
		mvc.perform(post("/api/warehouses/SOF/products/P-999/sales").with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void requestWithoutCsrfTokenIsRejected() throws Exception {
		mvc.perform(post(MILK_IN_SOFIA + "/receipts").contentType(MediaType.APPLICATION_JSON)
				.content("{\"quantity\": 1}"))
				.andExpect(status().isForbidden());

		assertThat(stock()).isEqualTo(10);
	}

	private ResultActions send(String path, String json) throws Exception {
		return mvc.perform(post(MILK_IN_SOFIA + path).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	private long stock() {
		return movements.stockOf(sofia.getId(), milk.getId());
	}

}
