package com.diplomna.warehouse_ai.dto;

import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;

public record UserResponse(String username, Role role, boolean active, boolean locked) {

	public static UserResponse from(AppUser user, boolean locked) {
		return new UserResponse(user.getUsername(), user.getRole(), user.isActive(), locked);
	}

}
