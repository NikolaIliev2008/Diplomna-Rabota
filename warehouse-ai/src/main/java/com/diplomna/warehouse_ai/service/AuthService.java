package com.diplomna.warehouse_ai.service;

import com.diplomna.warehouse_ai.dto.ChangePasswordRequest;
import com.diplomna.warehouse_ai.dto.CurrentUserResponse;
import com.diplomna.warehouse_ai.exception.InvalidPasswordException;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private static final String ROLE_PREFIX = "ROLE_";

	private final AppUserRepository users;
	private final PasswordEncoder passwords;
	private final PasswordPolicy passwordPolicy;
	private final LoginAttemptService loginAttempts;
	private final SessionService sessions;

	public CurrentUserResponse currentUser(Authentication authentication) {
		Role role = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.filter(authority -> authority.startsWith(ROLE_PREFIX))
				.map(authority -> Role.valueOf(authority.substring(ROLE_PREFIX.length())))
				.findFirst()
				.orElseThrow();
		return new CurrentUserResponse(authentication.getName(), role);
	}

	@Transactional(noRollbackFor = InvalidPasswordException.class)
	public void changePassword(String username, ChangePasswordRequest request, String currentSessionId) {
		AppUser user = users.findForUpdateByUsername(username).orElseThrow();
		if (loginAttempts.isLocked(user)) {
			throw new InvalidPasswordException("Account is locked after too many wrong passwords, try again later");
		}
		if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
			loginAttempts.recordFailure(user);
			throw new InvalidPasswordException("Current password is wrong");
		}
		passwordPolicy.check(request.newPassword());
		user.changePasswordHash(passwords.encode(request.newPassword()));
		sessions.endSessions(username, currentSessionId);
	}

}
