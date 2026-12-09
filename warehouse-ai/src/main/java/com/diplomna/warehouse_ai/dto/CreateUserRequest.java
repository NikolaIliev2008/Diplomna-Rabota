package com.diplomna.warehouse_ai.dto;

import com.diplomna.warehouse_ai.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
		@NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "[a-z0-9._-]+") String username,
		@NotBlank String password,
		@NotNull Role role,
		@Email @Size(max = 254) String email) {
}
