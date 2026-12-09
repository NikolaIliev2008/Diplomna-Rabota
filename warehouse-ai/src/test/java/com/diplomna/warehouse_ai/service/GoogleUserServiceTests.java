package com.diplomna.warehouse_ai.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GoogleUserServiceTests {

	private final AppUserRepository users = mock(AppUserRepository.class);
	private final LoginAttemptService loginAttempts = mock(LoginAttemptService.class);
	private final AppUser maria = new AppUser("maria", "hash", Role.MANAGER);

	@BeforeEach
	void setUp() {
		maria.changeEmail("maria@example.com");
		when(users.findByEmail("maria@example.com")).thenReturn(Optional.of(maria));
	}

	@Test
	void registeredEmailSignsInAsOurUserWithRoleFromDatabase() {
		OidcUser user = signIn("Maria@Example.com", true);

		assertThat(user.getName()).isEqualTo("maria");
		assertThat(user.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_MANAGER");
		verify(loginAttempts).loginSucceeded("maria");
	}

	@Test
	void unknownEmailIsRejected() {
		assertRejected("stranger@example.com", true, GoogleUserService.NOT_REGISTERED);
	}

	@Test
	void unverifiedOrMissingEmailIsRejectedBeforeLookingUpUsers() {
		assertRejected("maria@example.com", false, GoogleUserService.UNVERIFIED_EMAIL);
		assertRejected("maria@example.com", null, GoogleUserService.UNVERIFIED_EMAIL);
		assertRejected(null, true, GoogleUserService.UNVERIFIED_EMAIL);
		verifyNoInteractions(users);
	}

	@Test
	void deactivatedUserIsRejected() {
		maria.setActive(false);

		assertRejected("maria@example.com", true, GoogleUserService.DISABLED);
	}

	@Test
	void lockedUserIsRejected() {
		when(loginAttempts.isLocked(maria)).thenReturn(true);

		assertRejected("maria@example.com", true, GoogleUserService.LOCKED);
		verify(loginAttempts, never()).loginSucceeded(any());
	}

	private void assertRejected(String email, Boolean verified, String code) {
		assertThatThrownBy(() -> signIn(email, verified))
				.isInstanceOfSatisfying(OAuth2AuthenticationException.class,
						failure -> assertThat(failure.getError().getErrorCode()).isEqualTo(code));
	}

	private OidcUser signIn(String email, Boolean verified) {
		OidcIdToken.Builder token = OidcIdToken.withTokenValue("id-token")
				.subject("google-42")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(60));
		if (email != null) {
			token.claim("email", email);
		}
		if (verified != null) {
			token.claim("email_verified", verified);
		}
		OidcUser fromGoogle = new DefaultOidcUser(List.of(), token.build());
		return new GoogleUserService(request -> fromGoogle, users, loginAttempts).loadUser(null);
	}

}
