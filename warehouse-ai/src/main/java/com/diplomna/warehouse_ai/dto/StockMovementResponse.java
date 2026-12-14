package com.diplomna.warehouse_ai.dto;

import java.time.Instant;

import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.StockMovement;

public record StockMovementResponse(Long id, int quantity, MovementType type, Instant occurredAt, String note) {

	public static StockMovementResponse from(StockMovement movement) {
		return new StockMovementResponse(movement.getId(), movement.getQuantity(), movement.getType(),
				movement.getOccurredAt(), movement.getNote());
	}

}
