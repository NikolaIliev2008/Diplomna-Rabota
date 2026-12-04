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
		create("admin", properties.adminPassword(), Role.ADMIN);
		create("manager", properties.managerPassword(), Role.MANAGER);
		create("employee", properties.employeePassword(), Role.EMPLOYEE);
	}

	private void create(String username, String password, Role role) {
		if (users.findByUsername(username).isEmpty()) {
			users.save(new AppUser(username, passwords.encode(password), role));
		}
	}

}
