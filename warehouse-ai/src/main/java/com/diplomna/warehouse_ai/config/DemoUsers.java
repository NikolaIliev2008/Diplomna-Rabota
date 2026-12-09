package com.diplomna.warehouse_ai.config;

import com.diplomna.warehouse_ai.model.AppUser;
import com.diplomna.warehouse_ai.model.Role;
import com.diplomna.warehouse_ai.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(DemoUsersProperties.class)
@ConditionalOnProperty(name = "app.demo-users.enabled", havingValue = "true")
public class DemoUsers implements ApplicationRunner {

	private final DemoUsersProperties properties;
	private final AppUserRepository users;
	private final PasswordEncoder passwords;

	@Override
	public void run(ApplicationArguments args) {
		AppUser admin = create("admin", properties.adminPassword(), Role.ADMIN);
		create("manager", properties.managerPassword(), Role.MANAGER);
		create("employee", properties.employeePassword(), Role.EMPLOYEE);
		giveEmail(admin, properties.adminEmail());
	}

	private AppUser create(String username, String password, Role role) {
		return users.findByUsername(username)
				.orElseGet(() -> users.save(new AppUser(username, passwords.encode(password), role)));
	}

	private void giveEmail(AppUser user, String email) {
		String normalized = AppUser.normalizeEmail(email);
		if (normalized != null && user.getEmail() == null && !users.existsByEmail(normalized)) {
			user.changeEmail(normalized);
			users.save(user);
		}
	}

}
