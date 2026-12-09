package com.diplomna.warehouse_ai.config;

import com.diplomna.warehouse_ai.service.GoogleUserService;
import jakarta.servlet.DispatcherType;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties({ LoginProperties.class, GoogleLoginProperties.class })
class SecurityConfig {

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	SessionRegistry sessionRegistry() {
		return new SessionRegistryImpl();
	}

	@Bean
	HttpSessionEventPublisher httpSessionEventPublisher() {
		return new HttpSessionEventPublisher();
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, LoginHandler loginHandler,
			SessionRegistry sessionRegistry, GoogleLoginProperties google, GoogleUserService googleUsers,
			GoogleLoginHandler googleLoginHandler) throws Exception {
		http
				.authorizeHttpRequests(requests -> requests
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers("/actuator/health", "/api/auth/csrf", "/api/auth/login-options").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
						.anyRequest().authenticated())
				.csrf(csrf -> csrf.spa())
				.requestCache(cache -> cache.disable())
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.sessionManagement(session -> session
						.maximumSessions(-1)
						.sessionRegistry(sessionRegistry)
						.expiredSessionStrategy(event -> event.getResponse().setStatus(HttpStatus.UNAUTHORIZED.value())))
				.formLogin(login -> login
						.loginProcessingUrl("/api/auth/login")
						.successHandler(loginHandler)
						.failureHandler(loginHandler))
				.logout(logout -> logout
						.logoutUrl("/api/auth/logout")
						.logoutSuccessHandler((request, response, user) -> response.setStatus(HttpStatus.NO_CONTENT.value())));
		if (google.enabled()) {
			http.oauth2Login(login -> login
					.clientRegistrationRepository(new InMemoryClientRegistrationRepository(google.registration()))
					.userInfoEndpoint(userInfo -> userInfo.oidcUserService(googleUsers))
					.successHandler(googleLoginHandler)
					.failureHandler(googleLoginHandler));
		}
		return http.build();
	}

}
