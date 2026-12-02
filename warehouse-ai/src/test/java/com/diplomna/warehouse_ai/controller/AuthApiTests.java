package com.diplomna.warehouse_ai.controller;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import com.diplomna.warehouse_ai.TestcontainersConfiguration;
import com.diplomna.warehouse_ai.config.DemoUsers;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
		"app.demo-users.manager-password=manager-test",
		"app.demo-users.worker-password=worker-test" })
@Import(TestcontainersConfiguration.class)
class AuthApiTests {

	@Value("${local.server.port}")
	int port;

	@Autowired
	AppUserRepository users;

	@Autowired
	PasswordEncoder passwords;

	@Autowired
	DemoUsers demoUsers;

	@Test
	void healthCheckIsPublic() throws Exception {
		assertThat(new Browser().get("/actuator/health").statusCode()).isEqualTo(200);
	}

	@Test
	void anonymousUserIsRejected() throws Exception {
		assertThat(new Browser().get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void managerCanLogInAndOut() throws Exception {
		Browser browser = new Browser();

		assertThat(browser.login("manager", "manager-test")).isEqualTo(204);
		HttpResponse<String> me = browser.get("/api/auth/me");
		assertThat(me.statusCode()).isEqualTo(200);
		assertThat(me.body()).contains("\"username\":\"manager\"", "\"role\":\"MANAGER\"");

		assertThat(browser.post("/api/auth/logout", "")).isEqualTo(204);
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void workerGetsWorkerRole() throws Exception {
		Browser browser = new Browser();

		assertThat(browser.login("worker", "worker-test")).isEqualTo(204);
		assertThat(browser.get("/api/auth/me").body()).contains("\"role\":\"WORKER\"");
	}

	@Test
	void wrongPasswordIsRejected() throws Exception {
		Browser browser = new Browser();

		assertThat(browser.login("manager", "wrong-password")).isEqualTo(401);
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void unknownOrMalformedUsernameIsRejected() throws Exception {
		for (String username : new String[] { "nobody", "", "bad\0name", "' or '1'='1" }) {
			assertThat(new Browser().login(username, "manager-test")).as(username).isEqualTo(401);
		}
	}

	@Test
	void loginWithoutCsrfTokenIsRejected() throws Exception {
		Browser browser = new Browser();

		assertThat(browser.postWithoutToken("/api/auth/login", form("manager", "manager-test"))).isEqualTo(403);
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void passwordsAreStoredOnlyAsHashes() {
		AppUser manager = users.findByUsername("manager").orElseThrow();

		assertThat(manager.getPasswordHash()).startsWith("$2").doesNotContain("manager-test");
		assertThat(passwords.matches("manager-test", manager.getPasswordHash())).isTrue();
		assertThat(passwords.matches("wrong-password", manager.getPasswordHash())).isFalse();
	}

	@Test
	void demoUsersAreCreatedOnlyOnce() {
		long before = users.count();

		demoUsers.run(new DefaultApplicationArguments());

		assertThat(users.count()).isEqualTo(before).isEqualTo(2);
	}

	private static String form(String username, String password) {
		return "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
				+ "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8);
	}

	private class Browser {

		private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
		private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

		HttpResponse<String> get(String path) throws IOException, InterruptedException {
			return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
		}

		int login(String username, String password) throws IOException, InterruptedException {
			return post("/api/auth/login", form(username, password));
		}

		int post(String path, String body) throws IOException, InterruptedException {
			get("/api/auth/csrf");
			HttpRequest request = formRequest(path, body).header("X-XSRF-TOKEN", csrfToken()).build();
			return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
		}

		int postWithoutToken(String path, String body) throws IOException, InterruptedException {
			return client.send(formRequest(path, body).build(), HttpResponse.BodyHandlers.discarding()).statusCode();
		}

		private HttpRequest.Builder formRequest(String path, String body) {
			return HttpRequest.newBuilder(uri(path))
					.header("Content-Type", "application/x-www-form-urlencoded")
					.POST(HttpRequest.BodyPublishers.ofString(body));
		}

		private String csrfToken() {
			return cookies.getCookieStore().getCookies().stream()
					.filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
					.map(HttpCookie::getValue)
					.findFirst()
					.orElseThrow();
		}

		private URI uri(String path) {
			return URI.create("http://127.0.0.1:" + port + path);
		}

	}

}
