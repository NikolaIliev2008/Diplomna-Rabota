package com.diplomna.warehouse_ai.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.diplomna.warehouse_ai.dto.ProductResponse;
import com.diplomna.warehouse_ai.dto.SupplierOfferResponse;
import com.diplomna.warehouse_ai.exception.ResourceNotFoundException;
import com.diplomna.warehouse_ai.model.Product;
import com.diplomna.warehouse_ai.model.Supplier;
import com.diplomna.warehouse_ai.model.SupplierProduct;
import com.diplomna.warehouse_ai.repository.ProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierProductRepository;
import com.diplomna.warehouse_ai.repository.SupplierRepository;
import com.diplomna.warehouse_ai.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTests {

	@Mock
	WarehouseRepository warehouses;

	@Mock
	ProductRepository products;

	@Mock
	SupplierRepository suppliers;

	@Mock
	SupplierProductRepository offers;

	@InjectMocks
	CatalogService catalogService;

	private final Product milk = new Product("P-001", "Fresh Milk Alpha 1 l", "Dairy", "Alpha", "1 l",
			new BigDecimal("1.90"), 10);

	@Test
	void findsProductAndConvertsItToResponse() {
		when(products.findBySku("P-001")).thenReturn(Optional.of(milk));

		ProductResponse response = catalogService.findProduct("P-001");

		assertThat(response.sku()).isEqualTo("P-001");
		assertThat(response.name()).isEqualTo("Fresh Milk Alpha 1 l");
		assertThat(response.priceEur()).isEqualByComparingTo("1.90");
	}

	@Test
	void unknownSkuThrowsNotFound() {
		when(products.findBySku("P-999")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> catalogService.findProduct("P-999"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessage("Product P-999 does not exist");
	}

	@Test
	void unknownWarehouseThrowsNotFound() {
		when(warehouses.findByCode("XXX")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> catalogService.requireWarehouse("XXX"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessage("Warehouse XXX does not exist");
	}

	@Test
	void convertsOffersWithSupplierData() {
		Supplier south = new Supplier("South Supplies", 3);
		when(products.findBySku("P-001")).thenReturn(Optional.of(milk));
		when(offers.findByProductIdOrderByCostEurAsc(milk.getId()))
				.thenReturn(List.of(new SupplierProduct(south, milk, new BigDecimal("1.10"))));

		List<SupplierOfferResponse> response = catalogService.findOffers("P-001");

		assertThat(response).singleElement().satisfies(offer -> {
			assertThat(offer.supplierName()).isEqualTo("South Supplies");
			assertThat(offer.leadTimeDays()).isEqualTo(3);
			assertThat(offer.costEur()).isEqualByComparingTo("1.10");
		});
	}

}
