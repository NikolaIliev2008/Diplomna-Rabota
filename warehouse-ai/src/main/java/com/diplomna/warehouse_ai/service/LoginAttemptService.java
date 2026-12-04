package com.diplomna.warehouse_ai.service;

import java.time.Clock;
import java.time.LocalDateTime;

import com.diplomna.warehouse_ai.config.LoginProperties;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

	private final AppUserRepository users;
	private final LoginProperties properties;
	private final Clock clock;

	@Transactional
	public void loginFailed(String username) {
		if (AppUserDetailsService.isValidUsername(username)) {
			users.findForUpdateByUsername(username).ifPresent(this::recordFailure);
		}
	}

	@Transactional
	public void loginSucceeded(String username) {
		users.findForUpdateByUsername(username).ifPresent(AppUser::recordSuccessfulLogin);
	}

	public void recordFailure(AppUser user) {
		LocalDateTime now = LocalDateTime.now(clock);
		if (!user.isLockedAt(now)) {
			user.recordFailedLogin(properties.maxFailedAttempts(), now.plus(properties.lockDuration()));
		}
	}

	public boolean isLocked(AppUser user) {
		return user.isLockedAt(LocalDateTime.now(clock));
	}

}
