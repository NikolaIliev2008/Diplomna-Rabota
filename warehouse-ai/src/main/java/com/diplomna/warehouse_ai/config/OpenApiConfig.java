package com.diplomna.warehouse_ai.config;

import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {

	private static final String AUTH_TAG = "Authentication";

	@Bean
	OpenAPI warehouseApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Warehouse AI API")
						.version("0.1")
						.description("Inventory, orders and shipments with AI agents. Log in with POST /api/auth/login first."))
				.path("/api/auth/login", new PathItem().post(loginOperation()))
				.path("/api/auth/logout", new PathItem().post(logoutOperation()));
	}

	private Operation loginOperation() {
		ObjectSchema form = new ObjectSchema();
		form.setProperties(Map.of("username", new StringSchema(), "password", new StringSchema().format("password")));
		form.setRequired(List.of("username", "password"));
		return new Operation()
				.addTagsItem(AUTH_TAG)
				.summary("Log in with username and password")
				.requestBody(new RequestBody().required(true).content(
						new Content().addMediaType("application/x-www-form-urlencoded", new MediaType().schema(form))))
				.responses(new ApiResponses()
						.addApiResponse("204", new ApiResponse().description("Logged in"))
						.addApiResponse("401", new ApiResponse().description("Wrong username or password"))
						.addApiResponse("403", new ApiResponse().description("Missing CSRF token")));
	}

	private Operation logoutOperation() {
		return new Operation()
				.addTagsItem(AUTH_TAG)
				.summary("Log out")
				.responses(new ApiResponses().addApiResponse("204", new ApiResponse().description("Logged out")));
	}

}
