package com.diplomna.warehouse_ai.service;

import java.util.List;

import com.diplomna.warehouse_ai.dto.CreateUserRequest;
import com.diplomna.warehouse_ai.dto.UserResponse;
import com.diplomna.warehouse_ai.exception.ConflictException;
import com.diplomna.warehouse_ai.exception.ResourceNotFoundException;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserAdminService {

	private final AppUserRepository users;
	private final PasswordEncoder passwords;
	private final PasswordPolicy passwordPolicy;
	private final LoginAttemptService loginAttempts;
	private final SessionService sessions;

	@Transactional(readOnly = true)
	public List<UserResponse> findAll() {
		return users.findAllByOrderByUsernameAsc().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public UserResponse find(String username) {
		return toResponse(require(username));
	}

	public UserResponse create(CreateUserRequest request) {
		if (users.existsByUsername(request.username())) {
			throw new ConflictException("User " + request.username() + " already exists");
		}
		String email = AppUser.normalizeEmail(request.email());
		if (email != null && users.existsByEmail(email)) {
			throw new ConflictException("Email " + email + " is already used by another user");
		}
		passwordPolicy.check(request.password());
		AppUser user = new AppUser(request.username(), passwords.encode(request.password()), request.role());
		user.changeEmail(email);
		String conflict = email == null
				? "User " + request.username() + " already exists"
				: "User " + request.username() + " or email " + email + " already exists";
		return toResponse(saveUnique(user, conflict));
	}

	public UserResponse changeEmail(String username, String newEmail) {
		AppUser user = require(username);
		String email = AppUser.normalizeEmail(newEmail);
		if (email != null && users.existsByEmailAndUsernameNot(email, username)) {
			throw new ConflictException("Email " + email + " is already used by another user");
		}
		user.changeEmail(email);
		return toResponse(saveUnique(user, "Email " + email + " is already used by another user"));
	}

	public void resetPassword(String username, String newPassword) {
		AppUser user = require(username);
		passwordPolicy.check(newPassword);
		user.changePasswordHash(passwords.encode(newPassword));
		sessions.endSessions(username, null);
	}

	public void setActive(String username, boolean active, String adminUsername) {
		if (!active && username.equals(adminUsername)) {
			throw new ConflictException("You cannot deactivate your own account");
		}
		require(username).setActive(active);
		if (!active) {
			sessions.endSessions(username, null);
		}
	}

	private AppUser saveUnique(AppUser user, String conflictMessage) {
		try {
			return users.saveAndFlush(user);
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException(conflictMessage);
		}
	}

	private AppUser require(String username) {
		return users.findByUsername(username)
				.orElseThrow(() -> new ResourceNotFoundException("User " + username + " does not exist"));
	}

	private UserResponse toResponse(AppUser user) {
		return UserResponse.from(user, loginAttempts.isLocked(user));
	}

}
