package com.diplomna.warehouse_ai.dto;

import com.diplomna.warehouse_ai.model.Role;

public record CurrentUserResponse(String username, Role role) {
}
