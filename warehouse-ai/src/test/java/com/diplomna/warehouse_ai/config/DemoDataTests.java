package com.diplomna.warehouse_ai.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.diplomna.warehouse_ai.TestcontainersConfiguration;
import com.diplomna.warehouse_ai.dto.InventoryItemResponse;
import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.StockMovement;
import com.diplomna.warehouse_ai.model.SupplierProduct;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import com.diplomna.warehouse_ai.service.StockService;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.demo-data.enabled=true")
@Import(TestcontainersConfiguration.class)
class DemoDataTests {

	private static final ZoneId SOFIA_ZONE = ZoneId.of("Europe/Sofia");

	private static final Sort OLDEST_FIRST = Sort.by(StockMovement::getOccurredAt, StockMovement::getId);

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

	@Autowired
	SupplierProductRepository offers;

	@Test
	void fillsBothWarehouses() {
		assertThat(stockService.findInventory("SOF")).hasSize(10);
		assertThat(stockService.findInventory("PLD")).hasSize(10);
		assertThat(quantityOf("SOF", "P-001")).isEqualTo(6);
	}

	@Test
	void eachWarehouseHasSomeProductsBelowReorderPoint() {
		assertThat(lowStockSkus("SOF")).containsExactly("P-001", "P-006", "P-007", "P-008");
		assertThat(lowStockSkus("PLD")).containsExactly("P-002", "P-004", "P-010");
	}

	@Test
	void oneProductIsSoldOut() {
		assertThat(quantityOf("SOF", "P-006")).isZero();
	}

	@Test
	void stockNeverGoesBelowZeroAtAnyMoment() {
		for (String warehouse : List.of("SOF", "PLD")) {
			for (Product product : products.findAll()) {
				long stock = 0;
				for (StockMovement movement : history(warehouse, product.getSku())) {
					stock += movement.getQuantity();
					assertThat(stock).as("%s in %s at %s", product.getSku(), warehouse, movement.getOccurredAt())
							.isNotNegative();
				}
			}
		}
	}

	@Test
	void waterGetsASecondDeliveryMidWeek() {
		List<StockMovement> receipts = receipts("SOF", "P-005");

		assertThat(receipts).hasSize(2);
		assertThat(Duration.between(receipts.get(0).getOccurredAt(), receipts.get(1).getOccurredAt()))
				.isEqualTo(Duration.ofDays(3));
	}

	@Test
	void lateDeliveryArrivesAfterTheShelfIsEmpty() {
		StockMovement late = receipts("PLD", "P-004").getLast();

		assertThat(late.getNote()).startsWith("Late delivery");
		assertThat(stockJustBefore("PLD", "P-004", late)).isZero();
	}

	@Test
	void chocolateSellsMuchMoreOnOneDay() {
		Collection<Integer> soldPerDay = history("SOF", "P-008").stream()
				.filter(movement -> movement.getType() == MovementType.SALE)
				.collect(Collectors.groupingBy(this::dayInSofia, Collectors.summingInt(movement -> -movement.getQuantity())))
				.values();

		assertThat(soldPerDay.stream().mapToInt(Integer::intValue).max().orElseThrow())
				.isGreaterThanOrEqualTo(3 * soldPerDay.stream().mapToInt(Integer::intValue).min().orElseThrow());
	}

	@Test
	void suppliersDifferInPriceFromProductToProduct() {
		List<BigDecimal> gaps = new ArrayList<>();
		for (Product product : products.findAll()) {
			Map<String, BigDecimal> costs = offers.findByProductIdOrderByCostEurAsc(product.getId()).stream()
					.collect(Collectors.toMap(offer -> offer.getSupplier().getName(), SupplierProduct::getCostEur));
			assertThat(costs.values()).allSatisfy(cost -> assertThat(cost).isPositive().isLessThan(product.getPriceEur()));
			gaps.add(costs.get("North Supplies").subtract(costs.get("South Supplies")));
		}

		assertThat(gaps).anySatisfy(gap -> assertThat(gap).isPositive());
		assertThat(gaps).anySatisfy(gap -> assertThat(gap).isNegative());
		assertThat(gaps.stream().map(BigDecimal::stripTrailingZeros).distinct()).hasSizeGreaterThan(3);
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
		List<StockMovement> history = history("SOF", "P-001");

		assertThat(history).filteredOn(movement -> movement.getType() == MovementType.RECEIPT)
				.isNotEmpty()
				.allSatisfy(receipt -> assertThat(hourInSofia(receipt)).isEqualTo(8));
		assertThat(history).filteredOn(movement -> movement.getType() == MovementType.SALE)
				.isNotEmpty()
				.allSatisfy(sale -> assertThat(hourInSofia(sale)).isEqualTo(18));
	}

	private List<StockMovement> history(String warehouseCode, String sku) {
		return movements.findByWarehouseIdAndProductId(warehouses.findByCode(warehouseCode).orElseThrow().getId(),
				products.findBySku(sku).orElseThrow().getId(), PageRequest.of(0, 200, OLDEST_FIRST)).getContent();
	}

	private List<StockMovement> receipts(String warehouseCode, String sku) {
		return history(warehouseCode, sku).stream()
				.filter(movement -> movement.getType() == MovementType.RECEIPT)
				.toList();
	}

	private long stockJustBefore(String warehouseCode, String sku, StockMovement movement) {
		return movements.stockAt(warehouses.findByCode(warehouseCode).orElseThrow().getId(),
				products.findBySku(sku).orElseThrow().getId(), movement.getOccurredAt().minusSeconds(1));
	}

	private long quantityOf(String warehouseCode, String sku) {
		return stockService.findInventory(warehouseCode).stream()
				.filter(item -> item.sku().equals(sku))
				.findFirst()
				.orElseThrow()
				.quantity();
	}

	private LocalDate dayInSofia(StockMovement movement) {
		return movement.getOccurredAt().atZone(SOFIA_ZONE).toLocalDate();
	}

	private static int hourInSofia(StockMovement movement) {
		return movement.getOccurredAt().atZone(SOFIA_ZONE).getHour();
	}

	private List<String> lowStockSkus(String warehouseCode) {
		return stockService.findInventory(warehouseCode).stream()
				.filter(item -> item.quantity() < item.reorderPoint())
				.map(InventoryItemResponse::sku)
				.toList();
	}

}
