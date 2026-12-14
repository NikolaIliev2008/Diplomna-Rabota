package com.diplomna.warehouse_ai.controller;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@HttpTest
class UserApiTests {

	private static final String PASSWORD = "first-password";
	private static final AtomicInteger NEXT_ID = new AtomicInteger();

	@Value("${local.server.port}")
	int port;

	@Autowired
	AppUserRepository users;

	@Autowired
	PasswordEncoder passwords;

	TestBrowser admin;

	@BeforeEach
	void logInAsAdmin() throws Exception {
		admin = new TestBrowser(port);
		assertThat(admin.login("admin", "admin-test").statusCode()).isEqualTo(204);
	}

	@Test
	void onlyAdminCanManageUsers() throws Exception {
		TestBrowser manager = new TestBrowser(port);
		manager.login("manager", "manager-test");
		TestBrowser employee = new TestBrowser(port);
		employee.login("employee", "employee-test");

		assertThat(manager.get("/api/users").statusCode()).isEqualTo(403);
		assertThat(employee.get("/api/users").statusCode()).isEqualTo(403);
		assertThat(employee.json("POST", "/api/users", newUserJson("sneaky", PASSWORD, "ADMIN")).statusCode())
				.isEqualTo(403);
		assertThat(users.findByUsername("sneaky")).isEmpty();
	}

	@Test
	void adminListsUsers() throws Exception {
		HttpResponse<String> list = admin.get("/api/users");

		assertThat(list.statusCode()).isEqualTo(200);
		assertThat(list.body()).contains("\"username\":\"admin\"", "\"username\":\"manager\"",
				"\"username\":\"employee\"").doesNotContain("password");
	}

	@Test
	void adminCreatesUserWhoCanLogIn() throws Exception {
		String username = nextUsername();

		HttpResponse<String> created = admin.json("POST", "/api/users", newUserJson(username, PASSWORD, "MANAGER"));

		assertThat(created.statusCode()).isEqualTo(201);
		assertThat(created.headers().firstValue("Location")).hasValue("/api/users/" + username);
		assertThat(created.body()).contains("\"role\":\"MANAGER\"", "\"active\":true", "\"locked\":false");
		TestBrowser browser = new TestBrowser(port);
		assertThat(browser.login(username, PASSWORD).statusCode()).isEqualTo(204);
		assertThat(browser.get("/api/auth/me").body()).contains("\"role\":\"MANAGER\"");
	}

	@Test
	void invalidNewUsersAreRejected() throws Exception {
		assertThat(admin.json("POST", "/api/users", newUserJson("manager", PASSWORD, "EMPLOYEE")).statusCode())
				.isEqualTo(409);
		assertThat(admin.json("POST", "/api/users", newUserJson(nextUsername(), "short", "EMPLOYEE")).statusCode())
				.isEqualTo(400);
		assertThat(admin.json("POST", "/api/users", newUserJson("Bad Name", PASSWORD, "EMPLOYEE")).statusCode())
				.isEqualTo(400);
		assertThat(admin.json("POST", "/api/users", newUserJson(nextUsername(), PASSWORD, "BOSS")).statusCode())
				.isEqualTo(400);
		assertThat(admin.json("POST", "/api/users", "{\"username\":\"no-role\",\"password\":\"first-password\"}")
				.statusCode()).isEqualTo(400);
	}

	@Test
	void requestsWithoutCsrfTokenAreRejected() throws Exception {
		String username = nextUsername();

		assertThat(admin.jsonWithoutToken("POST", "/api/users", newUserJson(username, PASSWORD, "EMPLOYEE"))
				.statusCode()).isEqualTo(403);
		assertThat(users.findByUsername(username)).isEmpty();
	}

	@Test
	void resetPasswordUnlocksAndLogsOut() throws Exception {
		AppUser user = newUser();
		TestBrowser userBrowser = loggedIn(user);
		user = users.findByUsername(user.getUsername()).orElseThrow();
		user.recordFailedLogin(1, Instant.now().plus(Duration.ofMinutes(15)));
		users.save(user);

		assertThat(admin.get("/api/users/" + user.getUsername()).body()).contains("\"locked\":true");
		assertThat(resetPassword(user.getUsername(), "new-password").statusCode()).isEqualTo(204);

		assertThat(admin.get("/api/users/" + user.getUsername()).body()).contains("\"locked\":false");
		assertThat(userBrowser.get("/api/auth/me").statusCode()).isEqualTo(401);
		assertThat(new TestBrowser(port).login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(401);
		assertThat(new TestBrowser(port).login(user.getUsername(), "new-password").statusCode()).isEqualTo(204);
	}

	@Test
	void resetRejectsWeakPasswordAndUnknownUser() throws Exception {
		assertThat(resetPassword(newUser().getUsername(), "short").statusCode()).isEqualTo(400);
		assertThat(resetPassword("nobody", "new-password").statusCode()).isEqualTo(404);
	}

	@Test
	void deactivationLogsOutAndBlocksLogin() throws Exception {
		AppUser user = newUser();
		TestBrowser userBrowser = loggedIn(user);

		assertThat(setActive(user.getUsername(), false).statusCode()).isEqualTo(204);

		assertThat(userBrowser.get("/api/auth/me").statusCode()).isEqualTo(401);
		assertThat(new TestBrowser(port).login(user.getUsername(), PASSWORD).body()).contains("Account is disabled");

		assertThat(setActive(user.getUsername(), true).statusCode()).isEqualTo(204);
		assertThat(new TestBrowser(port).login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(204);
	}

	@Test
	void adminCannotDeactivateOwnAccount() throws Exception {
		HttpResponse<String> response = setActive("admin", false);

		assertThat(response.statusCode()).isEqualTo(409);
		assertThat(response.body()).contains("You cannot deactivate your own account");
		assertThat(admin.get("/api/auth/me").statusCode()).isEqualTo(200);
	}

	@Test
	void adminCreatesUserWithEmailStoredInLowerCase() throws Exception {
		String username = nextUsername();
		String json = "{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"EMPLOYEE\",\"email\":\"%s@Example.COM\"}"
				.formatted(username, PASSWORD, username.toUpperCase());

		HttpResponse<String> created = admin.json("POST", "/api/users", json);

		assertThat(created.statusCode()).isEqualTo(201);
		assertThat(created.body()).contains("\"email\":\"" + username + "@example.com\"");
	}

	@Test
	void adminChangesAndRemovesEmail() throws Exception {
		String username = newUser().getUsername();

		HttpResponse<String> changed = setEmail(username, "\"" + username + "@example.com\"");
		assertThat(changed.statusCode()).isEqualTo(200);
		assertThat(changed.body()).contains("\"email\":\"" + username + "@example.com\"");

		assertThat(setEmail(username, "\"\"").body()).contains("\"email\":null");
		assertThat(users.findByUsername(username).orElseThrow().getEmail()).isNull();
	}

	@Test
	void emailCanBelongToOnlyOneUser() throws Exception {
		String first = newUser().getUsername();
		String second = newUser().getUsername();
		String email = "\"" + first + "@example.com\"";
		setEmail(first, email);

		assertThat(setEmail(first, email).statusCode()).isEqualTo(200);
		HttpResponse<String> taken = setEmail(second, email.toUpperCase());
		assertThat(taken.statusCode()).isEqualTo(409);
		assertThat(taken.body()).contains("already used by another user");
		assertThat(admin.json("POST", "/api/users",
				"{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"EMPLOYEE\",\"email\":%s}"
						.formatted(nextUsername(), PASSWORD, email)).statusCode()).isEqualTo(409);
	}

	@Test
	void invalidEmailIsRejected() throws Exception {
		assertThat(setEmail(newUser().getUsername(), "\"not-an-email\"").statusCode()).isEqualTo(400);
		assertThat(setEmail("nobody", "\"nobody@example.com\"").statusCode()).isEqualTo(404);
	}

	private HttpResponse<String> setEmail(String username, String emailJson) throws Exception {
		return admin.json("PUT", "/api/users/" + username + "/email", "{\"email\":%s}".formatted(emailJson));
	}

	private String nextUsername() {
		return "admin-test-user-" + NEXT_ID.incrementAndGet();
	}

	private AppUser newUser() {
		return users.save(new AppUser(nextUsername(), passwords.encode(PASSWORD), Role.EMPLOYEE));
	}

	private TestBrowser loggedIn(AppUser user) throws Exception {
		TestBrowser browser = new TestBrowser(port);
		assertThat(browser.login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(204);
		return browser;
	}

	private HttpResponse<String> resetPassword(String username, String newPassword) throws Exception {
		return admin.json("PUT", "/api/users/" + username + "/password",
				"{\"newPassword\":\"%s\"}".formatted(newPassword));
	}

	private HttpResponse<String> setActive(String username, boolean active) throws Exception {
		return admin.json("PUT", "/api/users/" + username + "/active", "{\"active\":%s}".formatted(active));
	}

	private static String newUserJson(String username, String password, String role) {
		return "{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}".formatted(username, password, role);
	}

}
