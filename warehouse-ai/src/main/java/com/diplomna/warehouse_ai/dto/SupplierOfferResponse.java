package com.diplomna.warehouse_ai.dto;

import java.math.BigDecimal;

import com.diplomna.warehouse_ai.model.SupplierProduct;

public record SupplierOfferResponse(Long supplierId, String supplierName, int leadTimeDays, BigDecimal costEur) {

	public static SupplierOfferResponse from(SupplierProduct offer) {
		return new SupplierOfferResponse(offer.getSupplier().getId(), offer.getSupplier().getName(),
				offer.getSupplier().getLeadTimeDays(), offer.getCostEur());
	}

}
