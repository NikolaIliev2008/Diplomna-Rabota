package com.diplomna.warehouse_ai.config;

import java.time.ZoneId;
import java.util.List;

import com.diplomna.warehouse_ai.TestcontainersConfiguration;
import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.StockMovement;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import com.diplomna.warehouse_ai.service.StockService;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;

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

	@Autowired
	WarehouseRepository warehouses;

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

	@Test
	void deliveriesAndSalesHappenInSofiaWorkingHours() {
		Long sofia = warehouses.findByCode("SOF").orElseThrow().getId();
		Long milk = products.findBySku("P-001").orElseThrow().getId();

		List<StockMovement> history = movements.findByWarehouseIdAndProductId(sofia, milk, Pageable.unpaged())
				.getContent();

		assertThat(history).filteredOn(movement -> movement.getType() == MovementType.RECEIPT)
				.allSatisfy(receipt -> assertThat(hourInSofia(receipt)).isEqualTo(8));
		assertThat(history).filteredOn(movement -> movement.getType() == MovementType.SALE)
				.isNotEmpty()
				.allSatisfy(sale -> assertThat(hourInSofia(sale)).isEqualTo(18));
	}

	private static int hourInSofia(StockMovement movement) {
		return movement.getOccurredAt().atZone(ZoneId.of("Europe/Sofia")).getHour();
	}

	private List<String> lowStockSkus(String warehouseCode) {
		return stockService.findInventory(warehouseCode).stream()
				.filter(item -> item.quantity() < item.reorderPoint())
				.map(InventoryItemResponse::sku)
				.toList();
	}

}
