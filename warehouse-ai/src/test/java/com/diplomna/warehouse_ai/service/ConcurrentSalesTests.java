package com.diplomna.warehouse_ai.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.diplomna.warehouse_ai.IntegrationTest;
import com.diplomna.warehouse_ai.dto.StockChangeRequest;
import com.diplomna.warehouse_ai.exception.ConflictException;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.Warehouse;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.StockMovementRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
@TestPropertySource(properties = "app.test.database=concurrent-sales")
class ConcurrentSalesTests {

	private static final int BUYERS = 30;

	private static final int STOCK = 10;

	private static final int ROUNDS = 5;

	@Autowired
	StockService stockService;

	@Autowired
	WarehouseRepository warehouses;

	@Autowired
	ProductRepository products;

	@Autowired
	StockMovementRepository movements;

	@Autowired
	PlatformTransactionManager transactions;

	@Test
	void simultaneousSalesNeverSellMoreThanTheStock() throws Exception {
		Warehouse warehouse = warehouses.save(new Warehouse("RACE", "Race Warehouse"));
		Product product = products.save(new Product("RACE-1", "Race Item", "Test", "Test", "1 pc",
				new BigDecimal("1.00"), 0));

		for (int round = 1; round <= ROUNDS; round++) {
			stockService.recordReceipt("RACE", "RACE-1", new StockChangeRequest(STOCK, null));

			assertThat(sellAtTheSameTime()).as("sales in round %d", round).isEqualTo(STOCK);
			assertThat(movements.stockOf(warehouse.getId(), product.getId())).as("stock after round %d", round)
					.isZero();
		}
	}

	@Test
	void secondSaleWaitsUntilTheFirstIsSavedAndThenSeesIt() throws Exception {
		Warehouse warehouse = warehouses.save(new Warehouse("WAIT", "Wait Warehouse"));
		Product product = products.save(new Product("WAIT-1", "Last Item", "Test", "Test", "1 pc",
				new BigDecimal("1.00"), 0));
		stockService.recordReceipt("WAIT", "WAIT-1", new StockChangeRequest(1, null));
		CountDownLatch firstSold = new CountDownLatch(1);
		CountDownLatch commitFirst = new CountDownLatch(1);

		try (ExecutorService buyers = Executors.newFixedThreadPool(2)) {
			Future<?> first = buyers.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
				stockService.recordSale("WAIT", "WAIT-1", new StockChangeRequest(1, null));
				firstSold.countDown();
				awaitQuietly(commitFirst);
			}));
			try {
				assertThat(firstSold.await(10, TimeUnit.SECONDS)).isTrue();
				Future<Boolean> second = buyers.submit(() -> trySell("WAIT", "WAIT-1"));

				assertThatThrownBy(() -> second.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);

				commitFirst.countDown();
				first.get(10, TimeUnit.SECONDS);
				assertThat(second.get(10, TimeUnit.SECONDS)).isFalse();
			} finally {
				commitFirst.countDown();
			}
		}
		assertThat(movements.stockOf(warehouse.getId(), product.getId())).isZero();
	}

	private boolean trySell(String warehouseCode, String sku) {
		try {
			stockService.recordSale(warehouseCode, sku, new StockChangeRequest(1, null));
			return true;
		} catch (ConflictException exception) {
			return false;
		}
	}

	private static void awaitQuietly(CountDownLatch latch) {
		try {
			latch.await();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private long sellAtTheSameTime() throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Boolean>> sales = new ArrayList<>();
		try (ExecutorService buyers = Executors.newFixedThreadPool(BUYERS)) {
			for (int i = 0; i < BUYERS; i++) {
				sales.add(buyers.submit(() -> {
					start.await();
					return trySell("RACE", "RACE-1");
				}));
			}
			start.countDown();
		}
		long sold = 0;
		for (Future<Boolean> sale : sales) {
			if (sale.get()) {
				sold++;
			}
		}
		return sold;
	}
}
