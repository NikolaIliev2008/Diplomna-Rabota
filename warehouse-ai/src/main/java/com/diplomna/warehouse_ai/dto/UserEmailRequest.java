package com.diplomna.warehouse_ai.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserEmailRequest(@Email @Size(max = 254) String email) {
}
