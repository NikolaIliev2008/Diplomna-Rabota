package com.diplomna.warehouse_ai.service;

import java.time.Clock;
import java.time.LocalDateTime;

import com.diplomna.warehouse_ai.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class AppUserDetailsService implements UserDetailsService {

	private final AppUserRepository users;
	private final Clock clock;

	static boolean isValidUsername(String username) {
		return username != null && username.indexOf('\0') < 0;
	}

	@Override
	public UserDetails loadUserByUsername(String username) {
		if (!isValidUsername(username)) {
			throw new UsernameNotFoundException("Invalid username");
		}
		LocalDateTime now = LocalDateTime.now(clock);
		return users.findByUsername(username)
				.map(user -> User.withUsername(user.getUsername())
						.password(user.getPasswordHash())
						.roles(user.getRole().name())
						.disabled(!user.isActive())
						.accountLocked(user.isLockedAt(now))
						.build())
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}

}
