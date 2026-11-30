package com.diplomna.warehouse_ai.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.demo-users")
record DemoUsersProperties(String managerPassword, String workerPassword) {
}
