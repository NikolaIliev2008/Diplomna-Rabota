package com.diplomna.warehouse_ai.service;

import java.util.Optional;

import com.diplomna.warehouse_ai.dto.CreateUserRequest;
import com.diplomna.warehouse_ai.exception.ConflictException;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserAdminServiceTests {

	private final AppUserRepository users = mock(AppUserRepository.class);
	private final PasswordEncoder passwords = mock(PasswordEncoder.class);
	private final UserAdminService service = new UserAdminService(users, passwords, new PasswordPolicy(),
			mock(LoginAttemptService.class), mock(SessionService.class));

	@Test
	void userCreatedByAnotherAdminAtTheSameMomentGivesConflict() {
		when(users.existsByUsername("ivan")).thenReturn(false);
		when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("app_user_username_key"));

		assertThatThrownBy(() -> service.create(new CreateUserRequest("ivan", "long-password", Role.EMPLOYEE, null)))
				.isInstanceOf(ConflictException.class)
				.hasMessage("User ivan already exists");
	}

	@Test
	void emailTakenByAnotherAdminAtTheSameMomentGivesConflict() {
		when(users.findByUsername("ivan")).thenReturn(Optional.of(new AppUser("ivan", "hash", Role.EMPLOYEE)));
		when(users.existsByEmailAndUsernameNot("ivan@example.com", "ivan")).thenReturn(false);
		when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("app_user_email_key"));

		assertThatThrownBy(() -> service.changeEmail("ivan", "ivan@example.com"))
				.isInstanceOf(ConflictException.class)
				.hasMessage("Email ivan@example.com is already used by another user");
	}

}
