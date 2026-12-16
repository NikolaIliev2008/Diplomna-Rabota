package com.diplomna.warehouse_ai.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

	private static final int SALES_DAYS = 6;

	private static final List<Item> ITEMS = List.of(
			item("P-001", "Fresh Milk Alpha 1 l", "Dairy", "Alpha", "1 l",
					prices("1.90", "1.30", "1.24"), reorderAt(20), sofia(60, 52), plovdiv(40, 18)),
			item("P-002", "Coffee Beta 250 g", "Drinks", "Beta", "250 g",
					prices("4.50", "3.10", "3.35"), reorderAt(8), sofia(30, 12), plovdiv(24, 20)),
			item("P-003", "Yogurt Alpha 400 g", "Dairy", "Alpha", "400 g",
					prices("1.20", "0.80", "0.78"), reorderAt(15), sofia(50, 21), plovdiv(40, 22)),
			item("P-004", "Cheese Gamma 200 g", "Dairy", "Gamma", "200 g",
					prices("3.40", "2.40", "2.10"), reorderAt(10), sofia(25, 9), plovdiv(8, 14)),
			item("P-005", "Mineral Water Delta 1.5 l", "Drinks", "Delta", "1.5 l",
					prices("0.80", "0.45", "0.45"), reorderAt(40), sofia(40, 70), plovdiv(90, 40)),
			item("P-006", "Orange Juice Beta 1 l", "Drinks", "Beta", "1 l",
					prices("2.60", "1.70", "1.82"), reorderAt(12), sofia(36, 36), plovdiv(24, 8)),
			item("P-007", "White Bread Omega 500 g", "Bakery", "Omega", "500 g",
					prices("1.10", "0.70", "0.66"), reorderAt(25), sofia(80, 64), plovdiv(60, 30)),
			item("P-008", "Chocolate Sigma 100 g", "Snacks", "Sigma", "100 g",
					prices("2.20", "1.40", "1.25"), reorderAt(15), sofia(40, 18), plovdiv(30, 12)),
			item("P-009", "Crackers Sigma 150 g", "Snacks", "Sigma", "150 g",
					prices("1.60", "1.00", "1.08"), reorderAt(10), sofia(30, 11), plovdiv(20, 6)),
			item("P-010", "Dish Soap Kappa 500 ml", "Household", "Kappa", "500 ml",
					prices("2.90", "1.90", "1.55"), reorderAt(6), sofia(18, 5), plovdiv(12, 9)));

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
		Map<String, Product> bySku = new HashMap<>();

		for (Item item : ITEMS) {
			Product product = products.save(new Product(item.sku(), item.name(), item.category(), item.brand(),
					item.packageSize(), item.prices().sale(), item.reorderPoint()));
			bySku.put(product.getSku(), product);
			offers.save(new SupplierProduct(north, product, item.prices().north()));
			offers.save(new SupplierProduct(south, product, item.prices().south()));
			week(sofia, product, item.sofia(), weekAgo);
			week(plovdiv, product, item.plovdiv(), weekAgo);
		}

		record(sofia, bySku.get("P-005"), 80, MovementType.RECEIPT, weekAgo.plusDays(3), "Mid-week delivery");
		record(plovdiv, bySku.get("P-004"), 12, MovementType.RECEIPT, weekAgo.plusDays(4).withHour(15),
				"Late delivery, ordered for two days earlier");
		record(sofia, bySku.get("P-008"), -9, MovementType.SALE, weekAgo.plusDays(5).withHour(13), null);
		record(sofia, bySku.get("P-001"), -2, MovementType.ADJUSTMENT, weekAgo.plusDays(5), "Two bottles damaged");
	}

	private void week(Warehouse warehouse, Product product, Week week, ZonedDateTime start) {
		record(warehouse, product, week.received(), MovementType.RECEIPT, start, "Opening delivery");
		for (int day = 1; day <= SALES_DAYS; day++) {
			int quantity = week.sold() / SALES_DAYS + (day <= week.sold() % SALES_DAYS ? 1 : 0);
			if (quantity > 0) {
				record(warehouse, product, -quantity, MovementType.SALE, start.plusDays(day).withHour(18), null);
			}
		}
	}

	private void record(Warehouse warehouse, Product product, int quantity, MovementType type, ZonedDateTime at,
			String note) {
		movements.save(new StockMovement(warehouse, product, quantity, type, at.toInstant(), note));
	}

	private static Item item(String sku, String name, String category, String brand, String packageSize,
			Prices prices, int reorderPoint, Week sofia, Week plovdiv) {
		return new Item(sku, name, category, brand, packageSize, prices, reorderPoint, sofia, plovdiv);
	}

	private static Prices prices(String sale, String north, String south) {
		return new Prices(new BigDecimal(sale), new BigDecimal(north), new BigDecimal(south));
	}

	private static int reorderAt(int quantity) {
		return quantity;
	}

	private static Week sofia(int received, int sold) {
		return new Week(received, sold);
	}

	private static Week plovdiv(int received, int sold) {
		return new Week(received, sold);
	}

	private record Item(String sku, String name, String category, String brand, String packageSize, Prices prices,
			int reorderPoint, Week sofia, Week plovdiv) {
	}

	private record Prices(BigDecimal sale, BigDecimal north, BigDecimal south) {

		private Prices {
			if (north.signum() <= 0 || south.signum() <= 0) {
				throw new IllegalArgumentException("A supplier cost must be more than zero");
			}
			if (north.compareTo(sale) >= 0 || south.compareTo(sale) >= 0) {
				throw new IllegalArgumentException("A supplier cost must be less than the sale price");
			}
		}

	}

	private record Week(int received, int sold) {
	}

}
