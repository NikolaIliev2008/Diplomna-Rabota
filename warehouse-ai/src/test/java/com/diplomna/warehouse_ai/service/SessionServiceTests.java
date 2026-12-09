package com.diplomna.warehouse_ai.service;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;

import static org.assertj.core.api.Assertions.assertThat;

class SessionServiceTests {

	private final SessionRegistry registry = new SessionRegistryImpl();
	private final SessionService service = new SessionService(registry);

	@Test
	void endsPasswordAndGoogleSessionsOfOneUserOnly() {
		registry.registerNewSession("password-session", User.withUsername("ivan").password("x").roles("EMPLOYEE").build());
		registry.registerNewSession("google-session", googleUser("ivan"));
		registry.registerNewSession("kept-session", googleUser("ivan"));
		registry.registerNewSession("other-user-session", googleUser("maria"));

		service.endSessions("ivan", "kept-session");

		assertThat(registry.getSessionInformation("password-session").isExpired()).isTrue();
		assertThat(registry.getSessionInformation("google-session").isExpired()).isTrue();
		assertThat(registry.getSessionInformation("kept-session").isExpired()).isFalse();
		assertThat(registry.getSessionInformation("other-user-session").isExpired()).isFalse();
	}

	private static GoogleUser googleUser(String username) {
		OidcIdToken token = OidcIdToken.withTokenValue("id-token")
				.subject("google-" + username)
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(60))
				.build();
		return new GoogleUser(username, List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")), token, null);
	}

}
