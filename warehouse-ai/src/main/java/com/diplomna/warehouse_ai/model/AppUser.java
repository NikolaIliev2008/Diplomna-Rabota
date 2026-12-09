package com.diplomna.warehouse_ai.model;

import java.time.LocalDateTime;
import java.util.Locale;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String username;

	private String passwordHash;

	private String email;

	@Enumerated(EnumType.STRING)
	private Role role;

	private boolean active = true;

	private int failedLoginAttempts;

	private LocalDateTime lockedUntil;

	public AppUser(String username, String passwordHash, Role role) {
		this.username = username;
		this.passwordHash = passwordHash;
		this.role = role;
	}

	public boolean isLockedAt(LocalDateTime moment) {
		return lockedUntil != null && lockedUntil.isAfter(moment);
	}

	public void recordFailedLogin(int maxAttempts, LocalDateTime lockUntil) {
		failedLoginAttempts++;
		if (failedLoginAttempts >= maxAttempts) {
			failedLoginAttempts = 0;
			lockedUntil = lockUntil;
		}
	}

	public void recordSuccessfulLogin() {
		failedLoginAttempts = 0;
		lockedUntil = null;
	}

	public void changePasswordHash(String newPasswordHash) {
		passwordHash = newPasswordHash;
		recordSuccessfulLogin();
	}

	public static String normalizeEmail(String email) {
		return email == null || email.isBlank() ? null : email.strip().toLowerCase(Locale.ROOT);
	}

	public void changeEmail(String newEmail) {
		email = normalizeEmail(newEmail);
	}

	public void setActive(boolean active) {
		this.active = active;
	}

}
