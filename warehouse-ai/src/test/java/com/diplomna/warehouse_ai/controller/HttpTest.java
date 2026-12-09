package com.diplomna.warehouse_ai.controller;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.diplomna.warehouse_ai.TestcontainersConfiguration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
		"app.demo-data.enabled=false",
		"app.demo-users.admin-password=admin-test",
		"app.demo-users.manager-password=manager-test",
		"app.demo-users.employee-password=employee-test",
		"app.demo-users.admin-email=admin@waremind.test",
		"app.google.client-id=test-client-id",
		"app.google.client-secret=test-client-secret",
		"app.google.frontend-url=http://localhost:5173" })
@Import(TestcontainersConfiguration.class)
@interface HttpTest {
}
