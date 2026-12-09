package com.diplomna.warehouse_ai.config;

import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleLoginHandlerTests {

	@Test
	void ourOwnReasonsAreSentToTheFrontend() {
		assertThat(GoogleLoginHandler.errorCode(oauthFailure("not_registered"))).isEqualTo("not_registered");
		assertThat(GoogleLoginHandler.errorCode(oauthFailure("locked"))).isEqualTo("locked");
	}

	@Test
	void anythingElseBecomesAGeneralFailure() {
		assertThat(GoogleLoginHandler.errorCode(oauthFailure("access_denied"))).isEqualTo("failed");
		assertThat(GoogleLoginHandler.errorCode(oauthFailure("<script>"))).isEqualTo("failed");
		assertThat(GoogleLoginHandler.errorCode(new BadCredentialsException("no"))).isEqualTo("failed");
	}

	private static OAuth2AuthenticationException oauthFailure(String code) {
		return new OAuth2AuthenticationException(new OAuth2Error(code));
	}

}
