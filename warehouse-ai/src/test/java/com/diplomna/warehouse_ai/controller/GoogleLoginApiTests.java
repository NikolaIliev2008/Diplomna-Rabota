package com.diplomna.warehouse_ai.controller;

import java.net.URLDecoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Value;

import static org.assertj.core.api.Assertions.assertThat;

@HttpTest
class GoogleLoginApiTests {

	@Value("${local.server.port}")
	int port;

	TestBrowser browser;

	@BeforeEach
	void openBrowser() {
		browser = new TestBrowser(port);
	}

	@Test
	void loginOptionsArePublic() throws Exception {
		HttpResponse<String> options = browser.get("/api/auth/login-options");

		assertThat(options.statusCode()).isEqualTo(200);
		assertThat(options.body()).isEqualTo("{\"google\":true}");
	}

	@Test
	void googleLoginStartsAtGoogleWithOurClientAndRedirect() throws Exception {
		HttpResponse<String> start = browser.get("/oauth2/authorization/google");

		assertThat(start.statusCode()).isEqualTo(302);
		String location = URLDecoder.decode(start.headers().firstValue("Location").orElseThrow(), StandardCharsets.UTF_8);
		assertThat(location)
				.startsWith("https://accounts.google.com/o/oauth2/v2/auth?")
				.contains("response_type=code", "client_id=test-client-id", "scope=openid profile email",
						"redirect_uri=http://localhost:5173/login/oauth2/code/google", "state=", "nonce=")
				.doesNotContain("test-client-secret");
	}

	@Test
	void forgedCallbackGoesBackToLoginPageWithoutSigningIn() throws Exception {
		browser.get("/oauth2/authorization/google");

		HttpResponse<String> callback = browser.get("/login/oauth2/code/google?code=fake-code&state=forged-state");

		assertThat(callback.statusCode()).isEqualTo(302);
		assertThat(callback.headers().firstValue("Location")).hasValue("http://localhost:5173/?googleError=failed");
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void demoAdminGetsTheEmailFromSettings() throws Exception {
		browser.login("admin", "admin-test");

		assertThat(browser.get("/api/users/admin").body()).contains("\"email\":\"admin@waremind.test\"");
	}

}
