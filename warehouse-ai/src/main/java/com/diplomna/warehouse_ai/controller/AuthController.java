package com.diplomna.warehouse_ai.controller;

import com.diplomna.warehouse_ai.dto.CurrentUserResponse;
import com.diplomna.warehouse_ai.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

	private final AuthService authService;

	@GetMapping("/csrf")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Get a CSRF token cookie before the first POST request")
	public void csrf() {
	}

	@GetMapping("/me")
	@Operation(summary = "Get the logged-in user")
	public CurrentUserResponse me(Authentication authentication) {
		return authService.currentUser(authentication);
	}

}
