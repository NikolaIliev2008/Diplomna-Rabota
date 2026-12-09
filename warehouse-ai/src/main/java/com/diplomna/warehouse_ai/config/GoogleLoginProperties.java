package com.diplomna.warehouse_ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;

@ConfigurationProperties("app.google")
public record GoogleLoginProperties(String clientId, String clientSecret, String frontendUrl) {

	public boolean enabled() {
		return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
	}

	ClientRegistration registration() {
		return CommonOAuth2Provider.GOOGLE.getBuilder("google")
				.clientId(clientId)
				.clientSecret(clientSecret)
				.redirectUri(frontendUrl + "/login/oauth2/code/{registrationId}")
				.build();
	}

}
