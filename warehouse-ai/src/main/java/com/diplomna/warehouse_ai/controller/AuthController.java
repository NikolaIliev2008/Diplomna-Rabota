package com.diplomna.warehouse_ai.controller;

import com.diplomna.warehouse_ai.config.GoogleLoginProperties;
import com.diplomna.warehouse_ai.dto.ChangePasswordRequest;
import com.diplomna.warehouse_ai.dto.CurrentUserResponse;
import com.diplomna.warehouse_ai.dto.LoginOptionsResponse;
import com.diplomna.warehouse_ai.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

	private final AuthService authService;
	private final GoogleLoginProperties google;

	@GetMapping("/csrf")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Get a CSRF token cookie before the first POST request")
	public void csrf() {
	}

	@GetMapping("/login-options")
	@Operation(summary = "Which ways of signing in are turned on")
	public LoginOptionsResponse loginOptions() {
		return new LoginOptionsResponse(google.enabled());
	}

	@GetMapping("/me")
	@Operation(summary = "Get the logged-in user")
	public CurrentUserResponse me(Authentication authentication) {
		return authService.currentUser(authentication);
	}

	@PutMapping("/me/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Change your own password; your other sessions are logged out")
	public void changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest request,
			HttpSession session) {
		authService.changePassword(authentication.getName(), request, session.getId());
	}

}
