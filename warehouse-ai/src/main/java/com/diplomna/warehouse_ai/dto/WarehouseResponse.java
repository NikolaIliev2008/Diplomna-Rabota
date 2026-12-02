package com.diplomna.warehouse_ai.dto;

import com.diplomna.warehouse_ai.model.Warehouse;

public record WarehouseResponse(Long id, String code, String name) {

	public static WarehouseResponse from(Warehouse warehouse) {
		return new WarehouseResponse(warehouse.getId(), warehouse.getCode(), warehouse.getName());
	}

}
