package com.diplomna.warehouse_ai.controller;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@HttpTest
class AccountSecurityApiTests {

	private static final String PASSWORD = "first-password";
	private static final AtomicInteger NEXT_ID = new AtomicInteger();

	@Value("${local.server.port}")
	int port;

	@Autowired
	AppUserRepository users;

	@Autowired
	PasswordEncoder passwords;

	@Test
	void fiveWrongPasswordsLockTheAccount() throws Exception {
		AppUser user = newUser();
		TestBrowser browser = new TestBrowser(port);

		for (int attempt = 1; attempt <= 5; attempt++) {
			assertThat(browser.login(user.getUsername(), "wrong-password").statusCode()).isEqualTo(401);
		}
		HttpResponse<String> login = browser.login(user.getUsername(), PASSWORD);

		assertThat(login.statusCode()).isEqualTo(401);
		assertThat(login.body()).contains("Account is locked");
		assertThat(users.findByUsername(user.getUsername()).orElseThrow().getLockedUntil())
				.isAfter(Instant.now().plus(Duration.ofMinutes(14)));
	}

	@Test
	void successfulLoginResetsTheCounter() throws Exception {
		AppUser user = newUser();
		TestBrowser browser = new TestBrowser(port);

		for (int round = 1; round <= 2; round++) {
			for (int attempt = 1; attempt <= 4; attempt++) {
				browser.login(user.getUsername(), "wrong-password");
			}
			assertThat(browser.login(user.getUsername(), PASSWORD).statusCode()).as("round " + round)
					.isEqualTo(204);
		}
		assertThat(users.findByUsername(user.getUsername()).orElseThrow().getFailedLoginAttempts()).isZero();
	}

	@Test
	void lockEndsByItself() throws Exception {
		AppUser user = newUser();
		user.recordFailedLogin(1, Instant.now().minus(Duration.ofMinutes(1)));
		users.save(user);

		assertThat(new TestBrowser(port).login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(204);
	}

	@Test
	void deactivatedUserCannotLogIn() throws Exception {
		AppUser user = newUser();
		user.setActive(false);
		users.save(user);

		HttpResponse<String> login = new TestBrowser(port).login(user.getUsername(), PASSWORD);

		assertThat(login.statusCode()).isEqualTo(401);
		assertThat(login.body()).contains("Account is disabled");
	}

	@Test
	void userChangesOwnPassword() throws Exception {
		AppUser user = newUser();
		TestBrowser browser = loggedIn(user);

		assertThat(changePassword(browser, PASSWORD, "second-password").statusCode()).isEqualTo(204);
		browser.post("/api/auth/logout", "");

		assertThat(browser.login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(401);
		assertThat(browser.login(user.getUsername(), "second-password").statusCode()).isEqualTo(204);
	}

	@Test
	void wrongCurrentPasswordIsRejected() throws Exception {
		HttpResponse<String> response = changePassword(loggedIn(newUser()), "not-my-password", "second-password");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("Current password is wrong");
	}

	@Test
	void weakNewPasswordIsRejected() throws Exception {
		TestBrowser browser = loggedIn(newUser());

		assertThat(changePassword(browser, PASSWORD, "short").statusCode()).isEqualTo(400);
		assertThat(changePassword(browser, PASSWORD, "x".repeat(73)).statusCode()).isEqualTo(400);
		assertThat(changePassword(browser, PASSWORD, "").statusCode()).isEqualTo(400);
	}

	@Test
	void guessingCurrentPasswordAlsoLocksTheAccount() throws Exception {
		AppUser user = newUser();
		TestBrowser browser = loggedIn(user);

		for (int attempt = 1; attempt <= 5; attempt++) {
			changePassword(browser, "guess-" + attempt, "second-password");
		}
		HttpResponse<String> response = changePassword(browser, PASSWORD, "second-password");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("Account is locked");
		assertThat(new TestBrowser(port).login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(401);
	}

	@Test
	void changingPasswordLogsOutOtherSessions() throws Exception {
		AppUser user = newUser();
		TestBrowser laptop = loggedIn(user);
		TestBrowser phone = loggedIn(user);

		changePassword(laptop, PASSWORD, "second-password");

		assertThat(laptop.get("/api/auth/me").statusCode()).isEqualTo(200);
		assertThat(phone.get("/api/auth/me").statusCode()).isEqualTo(401);
	}

	@Test
	void changingPasswordNeedsLogin() throws Exception {
		assertThat(changePassword(new TestBrowser(port), PASSWORD, "second-password").statusCode()).isEqualTo(401);
	}

	private AppUser newUser() {
		String username = "account-user-" + NEXT_ID.incrementAndGet();
		return users.save(new AppUser(username, passwords.encode(PASSWORD), Role.EMPLOYEE));
	}

	private TestBrowser loggedIn(AppUser user) throws Exception {
		TestBrowser browser = new TestBrowser(port);
		assertThat(browser.login(user.getUsername(), PASSWORD).statusCode()).isEqualTo(204);
		return browser;
	}

	private static HttpResponse<String> changePassword(TestBrowser browser, String current, String next)
			throws Exception {
		return browser.json("PUT", "/api/auth/me/password",
				"{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next));
	}

}
