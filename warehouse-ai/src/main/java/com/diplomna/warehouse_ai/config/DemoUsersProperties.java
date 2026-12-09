package com.diplomna.warehouse_ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.demo-users")
record DemoUsersProperties(boolean enabled, String adminPassword, String managerPassword, String employeePassword,
		String adminEmail) {
}
