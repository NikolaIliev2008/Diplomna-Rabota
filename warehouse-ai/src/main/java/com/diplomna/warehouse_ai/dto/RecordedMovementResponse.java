package com.diplomna.warehouse_ai.dto;

import java.time.Instant;

import com.diplomna.warehouse_ai.model.MovementType;
import com.diplomna.warehouse_ai.model.StockMovement;

public record RecordedMovementResponse(Long id, MovementType type, int quantity, Instant occurredAt, String note,
		long stockAfter) {

	public static RecordedMovementResponse from(StockMovement movement, long stockAfter) {
		return new RecordedMovementResponse(movement.getId(), movement.getType(), movement.getQuantity(),
				movement.getOccurredAt(), movement.getNote(), stockAfter);
	}

}