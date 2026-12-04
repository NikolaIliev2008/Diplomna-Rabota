package com.diplomna.warehouse_ai.service;

import java.nio.charset.StandardCharsets;

import com.diplomna.warehouse_ai.exception.InvalidPasswordException;

import org.springframework.stereotype.Component;

@Component
class PasswordPolicy {

	static final int MIN_LENGTH = 8;
	static final int MAX_BYTES = 72;

	void check(String password) {
		if (password.length() < MIN_LENGTH || password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			throw new InvalidPasswordException(
					"Password must be at least " + MIN_LENGTH + " characters and at most " + MAX_BYTES + " bytes");
		}
	}

}
