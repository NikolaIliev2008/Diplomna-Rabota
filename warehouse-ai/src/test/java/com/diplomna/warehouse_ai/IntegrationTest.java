package com.diplomna.warehouse_ai;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = { "app.demo-data.enabled=false", "app.demo-users.admin-email=",
		"app.google.client-id=", "app.google.client-secret=" })
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {
}
