package com.diplomna.warehouse_ai.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import com.diplomna.warehouse_ai.config.LoginProperties;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LoginAttemptServiceTests {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 4, 10, 0);

	private final AppUserRepository users = mock(AppUserRepository.class);
	private final AppUser user = new AppUser("ivan", "hash", Role.EMPLOYEE);

	private LoginAttemptService service;

	@BeforeEach
	void setUp() {
		service = at(NOW);
		when(users.findForUpdateByUsername("ivan")).thenReturn(Optional.of(user));
	}

	@Test
	void fifthFailureLocksForFifteenMinutes() {
		failTimes(4);
		assertThat(service.isLocked(user)).isFalse();

		failTimes(1);

		assertThat(service.isLocked(user)).isTrue();
		assertThat(user.getLockedUntil()).isEqualTo(NOW.plusMinutes(15));
		assertThat(user.getFailedLoginAttempts()).isZero();
	}

	@Test
	void failuresWhileLockedDoNotExtendTheLock() {
		failTimes(5);

		at(NOW.plusMinutes(10)).loginFailed("ivan");

		assertThat(user.getLockedUntil()).isEqualTo(NOW.plusMinutes(15));
		assertThat(user.getFailedLoginAttempts()).isZero();
	}

	@Test
	void lockEndsAfterFifteenMinutes() {
		failTimes(5);

		assertThat(at(NOW.plusMinutes(14)).isLocked(user)).isTrue();
		assertThat(at(NOW.plusMinutes(15)).isLocked(user)).isFalse();
	}

	@Test
	void successResetsTheCounter() {
		failTimes(4);

		service.loginSucceeded("ivan");
		failTimes(4);

		assertThat(service.isLocked(user)).isFalse();
		assertThat(user.getFailedLoginAttempts()).isEqualTo(4);
	}

	@Test
	void usernameWithNulCharacterNeverReachesTheDatabase() {
		AppUserRepository untouched = mock(AppUserRepository.class);

		new LoginAttemptService(untouched, properties(), clock(NOW)).loginFailed("bad\0name");
		new LoginAttemptService(untouched, properties(), clock(NOW)).loginFailed(null);

		verifyNoInteractions(untouched);
	}

	@Test
	void unknownUserIsIgnored() {
		when(users.findForUpdateByUsername("nobody")).thenReturn(Optional.empty());

		service.loginFailed("nobody");

		assertThat(user.getFailedLoginAttempts()).isZero();
	}

	private void failTimes(int times) {
		for (int i = 0; i < times; i++) {
			service.loginFailed("ivan");
		}
	}

	private LoginAttemptService at(LocalDateTime moment) {
		return new LoginAttemptService(users, properties(), clock(moment));
	}

	private static LoginProperties properties() {
		return new LoginProperties(5, Duration.ofMinutes(15));
	}

	private static Clock clock(LocalDateTime moment) {
		return Clock.fixed(Instant.from(moment.atOffset(ZoneOffset.UTC)), ZoneOffset.UTC);
	}

}
