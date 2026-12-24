package com.diplomna.warehouse_ai.controller;

import com.diplomna.warehouse_ai.IntegrationTest;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
class OpenApiTests {

	@Autowired
	MockMvc mvc;

	@Test
	void apiDescriptionIsPublicAndListsAllEndpoints() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("WareMind API"))
				.andExpect(jsonPath("$.paths", hasKey("/api/auth/login")))
				.andExpect(jsonPath("$.paths", hasKey("/api/auth/me")))
				.andExpect(jsonPath("$.paths", hasKey("/api/auth/me/password")))
				.andExpect(jsonPath("$.paths", hasKey("/api/users/{username}/active")))
				.andExpect(jsonPath("$.paths", hasKey("/api/users/{username}/email")))
				.andExpect(jsonPath("$.paths", hasKey("/api/auth/login-options")))
				.andExpect(jsonPath("$.paths", hasKey("/api/products/{sku}/offers")))
				.andExpect(jsonPath("$.paths", hasKey("/api/warehouses/{warehouseCode}/products/{sku}/stock")))
				.andExpect(jsonPath("$.paths", hasKey("/api/warehouses/{warehouseCode}/products/{sku}/sales")))
				.andExpect(jsonPath("$.paths", hasKey("/api/warehouses/{warehouseCode}/products/{sku}/adjustments")))
				.andExpect(jsonPath("$.paths", hasKey("/api/suppliers")));
	}

	@Test
	void loginIsDocumentedAsForm() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(jsonPath("$.paths['/api/auth/login'].post.requestBody.content",
						hasKey("application/x-www-form-urlencoded")));
	}

	@Test
	void swaggerUiIsPublic() throws Exception {
		mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

	@Test
	void swaggerUiSendsCsrfToken() throws Exception {
		mvc.perform(get("/swagger-ui/swagger-initializer.js"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("XSRF-TOKEN")));
	}

}
