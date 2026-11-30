package com.diplomna.warehouse_ai.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

	record CurrentUser(String username, Role role) {
	}

	@GetMapping("/csrf")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void csrf() {
	}

	@GetMapping("/me")
	CurrentUser me(Authentication authentication) {
		Role role = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.filter(authority -> authority.startsWith("ROLE_"))
				.map(authority -> Role.valueOf(authority.substring("ROLE_".length())))
				.findFirst()
				.orElseThrow();
		return new CurrentUser(authentication.getName(), role);
	}

}
