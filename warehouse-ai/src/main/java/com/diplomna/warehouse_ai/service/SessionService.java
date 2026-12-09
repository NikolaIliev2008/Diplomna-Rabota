package com.diplomna.warehouse_ai.service;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class SessionService {

	private final SessionRegistry sessionRegistry;

	void endSessions(String username, String keepSessionId) {
		sessionRegistry.getAllPrincipals().stream()
				.filter(principal -> username.equals(usernameOf(principal)))
				.flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
				.filter(session -> !session.getSessionId().equals(keepSessionId))
				.forEach(SessionInformation::expireNow);
	}

	private static String usernameOf(Object principal) {
		return switch (principal) {
			case UserDetails user -> user.getUsername();
			case AuthenticatedPrincipal user -> user.getName();
			default -> null;
		};
	}

}
