package com.diplomna.warehouse_ai.controller;

import java.net.URI;
import java.util.List;

import com.diplomna.warehouse_ai.dto.CreateUserRequest;
import com.diplomna.warehouse_ai.dto.ResetPasswordRequest;
import com.diplomna.warehouse_ai.dto.UserActiveRequest;
import com.diplomna.warehouse_ai.dto.UserEmailRequest;
import com.diplomna.warehouse_ai.dto.UserResponse;
import com.diplomna.warehouse_ai.service.UserAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Users", description = "Account management, only for ADMIN")
public class UserController {

	private final UserAdminService userAdminService;

	@GetMapping
	@Operation(summary = "List all users")
	public List<UserResponse> users() {
		return userAdminService.findAll();
	}

	@GetMapping("/{username}")
	@Operation(summary = "Get one user")
	public UserResponse user(@PathVariable String username) {
		return userAdminService.find(username);
	}

	@PostMapping
	@Operation(summary = "Create a user")
	public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
		UserResponse user = userAdminService.create(request);
		return ResponseEntity.created(URI.create("/api/users/" + user.username())).body(user);
	}

	@PutMapping("/{username}/email")
	@Operation(summary = "Set the email a user signs in with through Google; an empty email removes it")
	public UserResponse changeEmail(@PathVariable String username, @Valid @RequestBody UserEmailRequest request) {
		return userAdminService.changeEmail(username, request.email());
	}

	@PutMapping("/{username}/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Reset a user's password, unlock the account and log out its sessions")
	public void resetPassword(@PathVariable String username, @Valid @RequestBody ResetPasswordRequest request) {
		userAdminService.resetPassword(username, request.newPassword());
	}

	@PutMapping("/{username}/active")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Activate or deactivate a user; a deactivated user is logged out and cannot log in")
	public void setActive(@PathVariable String username, @Valid @RequestBody UserActiveRequest request,
			Authentication authentication) {
		userAdminService.setActive(username, request.active(), authentication.getName());
	}

}
