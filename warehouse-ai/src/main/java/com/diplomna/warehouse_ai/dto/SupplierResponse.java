package com.diplomna.warehouse_ai.dto;

import com.diplomna.warehouse_ai.model.Supplier;

public record SupplierResponse(Long id, String name, int leadTimeDays) {

	public static SupplierResponse from(Supplier supplier) {
		return new SupplierResponse(supplier.getId(), supplier.getName(), supplier.getLeadTimeDays());
	}

}