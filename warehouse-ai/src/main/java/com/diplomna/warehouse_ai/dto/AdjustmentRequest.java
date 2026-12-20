package com.diplomna.warehouse_ai.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdjustmentRequest(
		@NotNull @Min(-100_000) @Max(100_000) Integer quantity,
		@NotBlank @Size(max = 200) String reason) {

	@AssertTrue(message = "must not be zero")
	boolean isQuantityNotZero() {
		return quantity == null || quantity != 0;
	}

}