package com.diplomna.warehouse_ai.controller;

import java.net.http.HttpResponse;

import com.diplomna.warehouse_ai.config.DemoUsers;
import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@HttpTest
class AuthApiTests {

	@Value("${local.server.port}")
	int port;

	@Autowired
	AppUserRepository users;

	@Autowired
	PasswordEncoder passwords;

	@Autowired
	DemoUsers demoUsers;

	TestBrowser browser;

	@BeforeEach
	void openBrowser() {
		browser = new TestBrowser(port);
	}

	@Test
	void healthCheckIsPublic() throws Exception {
		assertThat(browser.get("/actuator/health").statusCode()).isEqualTo(200);
	}

	@Test
	void anonymousUserIsRejected() throws Exception {
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void managerCanLogInAndOut() throws Exception {
		assertThat(browser.login("manager", "manager-test").statusCode()).isEqualTo(204);
		HttpResponse<String> me = browser.get("/api/auth/me");
		assertThat(me.statusCode()).isEqualTo(200);
		assertThat(me.body()).contains("\"username\":\"manager\"", "\"role\":\"MANAGER\"");

		assertThat(browser.post("/api/auth/logout", "").statusCode()).isEqualTo(204);
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void adminAndEmployeeGetTheirRoles() throws Exception {
		assertThat(browser.login("admin", "admin-test").statusCode()).isEqualTo(204);
		assertThat(browser.get("/api/auth/me").body()).contains("\"role\":\"ADMIN\"");

		TestBrowser other = new TestBrowser(port);
		assertThat(other.login("employee", "employee-test").statusCode()).isEqualTo(204);
		assertThat(other.get("/api/auth/me").body()).contains("\"role\":\"EMPLOYEE\"");
	}

	@Test
	void wrongPasswordIsRejected() throws Exception {
		HttpResponse<String> login = browser.login("manager", "wrong-password");

		assertThat(login.statusCode()).isEqualTo(401);
		assertThat(login.headers().firstValue("Content-Type")).hasValue("application/problem+json;charset=UTF-8");
		assertThat(login.body()).contains("\"title\":\"Login failed\"", "\"status\":401",
				"\"detail\":\"Wrong username or password\"", "\"instance\":\"/api/auth/login\"");
		assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void unknownOrMalformedUsernameIsRejected() throws Exception {
		for (String username : new String[] { "nobody", "", "bad\0name", "' or '1'='1" }) {
			assertThat(new TestBrowser(port).login(username, "manager-test").statusCode()).as(username)
					.isEqualTo(401);
		}
	}

	@Test
	void loginWithoutCsrfTokenIsRejected() throws Exception {
		assertThat(browser.postWithoutToken("/api/auth/login", TestBrowser.form("manager", "manager-test"))
				.statusCode()).isEqualTo(403);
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

		assertThat(users.count()).isEqualTo(before);
		assertThat(users.findByUsername("admin")).isPresent();
		assertThat(users.findByUsername("employee")).isPresent();
	}

}
