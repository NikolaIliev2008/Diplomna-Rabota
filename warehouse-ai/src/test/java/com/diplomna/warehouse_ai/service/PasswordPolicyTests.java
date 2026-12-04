package com.diplomna.warehouse_ai.service;

import com.diplomna.warehouse_ai.exception.InvalidPasswordException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTests {

	private final PasswordPolicy policy = new PasswordPolicy();

	@Test
	void acceptsEightCharactersUpToSeventyTwoBytes() {
		assertThatCode(() -> policy.check("12345678")).doesNotThrowAnyException();
		assertThatCode(() -> policy.check("x".repeat(72))).doesNotThrowAnyException();
	}

	@Test
	void rejectsTooShortPassword() {
		assertThatThrownBy(() -> policy.check("1234567")).isInstanceOf(InvalidPasswordException.class);
	}

	@Test
	void rejectsPasswordLongerThanBcryptCanHash() {
		assertThatThrownBy(() -> policy.check("x".repeat(73))).isInstanceOf(InvalidPasswordException.class);
	}

	@Test
	void countsBytesNotCharacters() {
		assertThatCode(() -> policy.check("ж".repeat(36))).doesNotThrowAnyException();
		assertThatThrownBy(() -> policy.check("ж".repeat(37))).isInstanceOf(InvalidPasswordException.class);
	}

}
