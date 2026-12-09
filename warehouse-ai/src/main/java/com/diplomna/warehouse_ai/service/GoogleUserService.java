package com.diplomna.warehouse_ai.service;

import java.util.List;
import java.util.Set;

import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.repository.AppUserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class GoogleUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

	public static final String UNVERIFIED_EMAIL = "unverified_email";
	public static final String NOT_REGISTERED = "not_registered";
	public static final String DISABLED = "disabled";
	public static final String LOCKED = "locked";
	public static final Set<String> ERRORS = Set.of(UNVERIFIED_EMAIL, NOT_REGISTERED, DISABLED, LOCKED);

	private final OAuth2UserService<OidcUserRequest, OidcUser> google;
	private final AppUserRepository users;
	private final LoginAttemptService loginAttempts;

	@Autowired
	public GoogleUserService(AppUserRepository users, LoginAttemptService loginAttempts) {
		this(new OidcUserService(), users, loginAttempts);
	}

	GoogleUserService(OAuth2UserService<OidcUserRequest, OidcUser> google, AppUserRepository users,
			LoginAttemptService loginAttempts) {
		this.google = google;
		this.users = users;
		this.loginAttempts = loginAttempts;
	}

	@Override
	public OidcUser loadUser(OidcUserRequest request) {
		OidcUser googleAccount = google.loadUser(request);
		String email = AppUser.normalizeEmail(googleAccount.getEmail());
		if (email == null || !Boolean.TRUE.equals(googleAccount.getEmailVerified())) {
			throw failure(UNVERIFIED_EMAIL);
		}
		AppUser user = users.findByEmail(email).orElseThrow(() -> failure(NOT_REGISTERED));
		if (!user.isActive()) {
			throw failure(DISABLED);
		}
		if (loginAttempts.isLocked(user)) {
			throw failure(LOCKED);
		}
		loginAttempts.loginSucceeded(user.getUsername());
		return new GoogleUser(user.getUsername(),
				List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
				googleAccount.getIdToken(), googleAccount.getUserInfo());
	}

	private static OAuth2AuthenticationException failure(String code) {
		return new OAuth2AuthenticationException(new OAuth2Error(code), code);
	}

}
