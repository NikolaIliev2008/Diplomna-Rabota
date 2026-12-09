package com.diplomna.warehouse_ai.config;

import java.io.IOException;

import com.diplomna.warehouse_ai.service.GoogleUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
class GoogleLoginHandler implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

	private final GoogleLoginProperties google;

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException {
		response.sendRedirect(google.frontendUrl() + "/");
	}

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		log.warn("Google sign-in failed: {}", exception.getMessage());
		response.sendRedirect(google.frontendUrl() + "/?googleError=" + errorCode(exception));
	}

	static String errorCode(AuthenticationException exception) {
		if (exception instanceof OAuth2AuthenticationException oauth
				&& GoogleUserService.ERRORS.contains(oauth.getError().getErrorCode())) {
			return oauth.getError().getErrorCode();
		}
		return "failed";
	}

}
