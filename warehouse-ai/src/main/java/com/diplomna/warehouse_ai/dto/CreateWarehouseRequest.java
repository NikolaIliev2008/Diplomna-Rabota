package com.diplomna.warehouse_ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateWarehouseRequest(
		@NotBlank @Size(min = 2, max = 20) @Pattern(regexp = "[A-Z0-9-]+") String code,
		@NotBlank @Size(max = 100) String name) {
}