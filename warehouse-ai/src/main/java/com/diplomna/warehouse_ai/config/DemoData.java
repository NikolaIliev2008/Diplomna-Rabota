package com.diplomna.warehouse_ai.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.StockMovement;
import com.diplomna.warehouse_ai.model.Supplier;
import com.diplomna.warehouse_ai.model.SupplierProduct;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBooleanProperty("app.demo-data.enabled")
public class DemoData implements ApplicationRunner {

	private static final ZoneId WAREHOUSE_ZONE = ZoneId.of("Europe/Sofia");

	private static final List<Item> ITEMS = List.of(
			new Item("P-001", "Fresh Milk Alpha 1 l", "Dairy", "Alpha", "1 l", "1.90", 20, "1.30", 60, 52, 40, 18),
			new Item("P-002", "Coffee Beta 250 g", "Drinks", "Beta", "250 g", "4.50", 8, "3.10", 30, 12, 24, 20),
			new Item("P-003", "Yogurt Alpha 400 g", "Dairy", "Alpha", "400 g", "1.20", 15, "0.80", 50, 21, 40, 22),
			new Item("P-004", "Cheese Gamma 200 g", "Dairy", "Gamma", "200 g", "3.40", 10, "2.40", 25, 9, 20, 14),
			new Item("P-005", "Mineral Water Delta 1.5 l", "Drinks", "Delta", "1.5 l", "0.80", 40, "0.45", 120, 70,
					90, 40),
			new Item("P-006", "Orange Juice Beta 1 l", "Drinks", "Beta", "1 l", "2.60", 12, "1.70", 36, 30, 24, 8),
			new Item("P-007", "White Bread Omega 500 g", "Bakery", "Omega", "500 g", "1.10", 25, "0.70", 80, 64, 60,
					30),
			new Item("P-008", "Chocolate Sigma 100 g", "Snacks", "Sigma", "100 g", "2.20", 15, "1.40", 40, 18, 30, 12),
			new Item("P-009", "Crackers Sigma 150 g", "Snacks", "Sigma", "150 g", "1.60", 10, "1.00", 30, 11, 20, 6),
			new Item("P-010", "Dish Soap Kappa 500 ml", "Household", "Kappa", "500 ml", "2.90", 6, "1.90", 18, 5, 12,
					9));

	private final WarehouseRepository warehouses;
	private final SupplierRepository suppliers;
	private final ProductRepository products;
	private final SupplierProductRepository offers;
	private final StockMovementRepository movements;
	private final Clock clock;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (warehouses.count() > 0) {
			return;
		}
		Warehouse sofia = warehouses.save(new Warehouse("SOF", "Sofia Warehouse"));
		Warehouse plovdiv = warehouses.save(new Warehouse("PLD", "Plovdiv Warehouse"));
		Supplier north = suppliers.save(new Supplier("North Supplies", 2));
		Supplier south = suppliers.save(new Supplier("South Supplies", 4));
		ZonedDateTime weekAgo = LocalDate.now(clock.withZone(WAREHOUSE_ZONE)).minusDays(7).atTime(8, 0)
				.atZone(WAREHOUSE_ZONE);

		for (Item item : ITEMS) {
			Product product = products.save(new Product(item.sku(), item.name(), item.category(), item.brand(),
					item.packageSize(), new BigDecimal(item.priceEur()), item.reorderPoint()));
			BigDecimal cost = new BigDecimal(item.costEur());
			offers.save(new SupplierProduct(north, product, cost));
			offers.save(new SupplierProduct(south, product, cost.subtract(new BigDecimal("0.05"))));
			stock(sofia, product, item.sofiaReceived(), item.sofiaSold(), weekAgo);
			stock(plovdiv, product, item.plovdivReceived(), item.plovdivSold(), weekAgo);
		}
		Product milk = products.findBySku("P-001").orElseThrow();
		movements.save(new StockMovement(sofia, milk, -2, MovementType.ADJUSTMENT, weekAgo.plusDays(5).toInstant(),
				"Two bottles damaged"));
	}

	private void stock(Warehouse warehouse, Product product, int received, int sold, ZonedDateTime start) {
		movements.save(new StockMovement(warehouse, product, received, MovementType.RECEIPT, start.toInstant(),
				"Opening delivery"));
		int days = 6;
		for (int day = 1; day <= days; day++) {
			int quantity = sold / days + (day <= sold % days ? 1 : 0);
			if (quantity > 0) {
				movements.save(new StockMovement(warehouse, product, -quantity, MovementType.SALE,
						start.plusDays(day).withHour(18).toInstant(), null));
			}
		}
	}

	private record Item(String sku, String name, String category, String brand, String packageSize, String priceEur,
			int reorderPoint, String costEur, int sofiaReceived, int sofiaSold, int plovdivReceived,
			int plovdivSold) {
	}

}
