package com.diplomna.warehouse_ai.service;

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

	@Override
	public UserDetails loadUserByUsername(String username) {
		if (username.indexOf('\0') >= 0) {
			throw new UsernameNotFoundException("Invalid username");
		}
		return users.findByUsername(username)
				.map(user -> User.withUsername(user.getUsername())
						.password(user.getPasswordHash())
						.roles(user.getRole().name())
						.build())
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}

}
