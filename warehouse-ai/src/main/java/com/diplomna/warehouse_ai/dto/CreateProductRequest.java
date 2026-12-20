package com.diplomna.warehouse_ai.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(
		@NotBlank @Size(max = 30) @Pattern(regexp = "[A-Z0-9-]+") String sku,
		@NotBlank @Size(max = 150) String name,
		@NotBlank @Size(max = 60) String category,
		@NotBlank @Size(max = 60) String brand,
		@NotBlank @Size(max = 30) String packageSize,
		@NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal priceEur,
		@NotNull @Min(0) @Max(1_000_000) Integer reorderPoint) {
}