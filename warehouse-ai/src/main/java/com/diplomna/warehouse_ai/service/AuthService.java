package com.diplomna.warehouse_ai.service;

import com.diplomna.warehouse_ai.dto.CurrentUserResponse;
import com.diplomna.warehouse_ai.model.Role;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

	private static final String ROLE_PREFIX = "ROLE_";

	public CurrentUserResponse currentUser(Authentication authentication) {
		Role role = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.filter(authority -> authority.startsWith(ROLE_PREFIX))
				.map(authority -> Role.valueOf(authority.substring(ROLE_PREFIX.length())))
				.findFirst()
				.orElseThrow();
		return new CurrentUserResponse(authentication.getName(), role);
	}

}
