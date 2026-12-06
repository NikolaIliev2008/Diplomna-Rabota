package com.diplomna.warehouse_ai.config;

import java.util.List;

import com.diplomna.warehouse_ai.TestcontainersConfiguration;
import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import com.diplomna.warehouse_ai.service.StockService;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.demo-data.enabled=true")
@Import(TestcontainersConfiguration.class)
class DemoDataTests {

	@Autowired
	DemoData demoData;

	@Autowired
	StockService stockService;

	@Autowired
	ProductRepository products;

	@Autowired
	StockMovementRepository movements;

	@Test
	void fillsBothWarehouses() {
		List<InventoryItemResponse> sofia = stockService.findInventory("SOF");
		List<InventoryItemResponse> plovdiv = stockService.findInventory("PLD");

		assertThat(sofia).hasSize(10);
		assertThat(plovdiv).hasSize(10);
		assertThat(sofia).allSatisfy(item -> assertThat(item.quantity()).isNotNegative());
		assertThat(sofia).filteredOn("sku", "P-001").singleElement()
				.satisfies(milk -> assertThat(milk.quantity()).isEqualTo(6));
	}

	@Test
	void eachWarehouseHasSomeProductsBelowReorderPoint() {
		assertThat(lowStockSkus("SOF")).containsExactly("P-001", "P-006", "P-007");
		assertThat(lowStockSkus("PLD")).containsExactly("P-002", "P-004", "P-010");
	}

	@Test
	void runsOnlyOnEmptyDatabase() {
		long productsBefore = products.count();
		long movementsBefore = movements.count();

		demoData.run(new DefaultApplicationArguments());

		assertThat(products.count()).isEqualTo(productsBefore);
		assertThat(movements.count()).isEqualTo(movementsBefore);
	}

	private List<String> lowStockSkus(String warehouseCode) {
		return stockService.findInventory(warehouseCode).stream()
				.filter(item -> item.quantity() < item.reorderPoint())
				.map(InventoryItemResponse::sku)
				.toList();
	}

}
