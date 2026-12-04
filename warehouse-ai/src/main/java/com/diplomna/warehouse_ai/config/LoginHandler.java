package com.diplomna.warehouse_ai.config;

import java.io.IOException;

import com.diplomna.warehouse_ai.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LoginHandler implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

	private final LoginAttemptService loginAttempts;

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) {
		loginAttempts.loginSucceeded(authentication.getName());
		response.setStatus(HttpStatus.NO_CONTENT.value());
	}

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		if (exception instanceof AuthenticationServiceException) {
			writeProblem(response, HttpStatus.SERVICE_UNAVAILABLE, "Login is unavailable, try again later");
			return;
		}
		if (exception instanceof BadCredentialsException) {
			loginAttempts.loginFailed(request.getParameter("username"));
		}
		String detail = switch (exception) {
			case LockedException locked -> "Account is locked after too many wrong passwords, try again later";
			case DisabledException disabled -> "Account is disabled";
			default -> "Wrong username or password";
		};
		writeProblem(response, HttpStatus.UNAUTHORIZED, detail);
	}

	private static void writeProblem(HttpServletResponse response, HttpStatus status, String detail)
			throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"title\":\"Login failed\",\"status\":%d,\"detail\":\"%s\"}"
				.formatted(status.value(), detail));
	}

}
