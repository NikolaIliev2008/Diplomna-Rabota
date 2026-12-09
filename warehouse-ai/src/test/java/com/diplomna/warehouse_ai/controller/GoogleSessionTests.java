package com.diplomna.warehouse_ai.controller;

import java.time.Instant;
import java.util.List;

import com.diplomna.warehouse_ai.IntegrationTest;
import com.diplomna.warehouse_ai.service.GoogleUser;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
class GoogleSessionTests {

	@Autowired
	MockMvc mvc;

	@Test
	void googleUserIsShownWithUsernameAndRoleFromOurDatabase() throws Exception {
		OidcIdToken token = OidcIdToken.withTokenValue("id-token")
				.subject("google-42")
				.claim("email", "maria@example.com")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(60))
				.build();
		GoogleUser maria = new GoogleUser("maria", List.of(new SimpleGrantedAuthority("ROLE_MANAGER")), token, null);

		mvc.perform(get("/api/auth/me").with(oidcLogin().oidcUser(maria)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("maria"))
				.andExpect(jsonPath("$.role").value("MANAGER"));
	}

	@Test
	void withoutGoogleKeysTheButtonIsHiddenAndTheEndpointClosed() throws Exception {
		mvc.perform(get("/api/auth/login-options"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.google").value(false));
		mvc.perform(get("/oauth2/authorization/google")).andExpect(status().isUnauthorized());
	}

}
