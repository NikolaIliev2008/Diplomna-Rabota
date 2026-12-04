package com.diplomna.warehouse_ai.controller;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

class TestBrowser {

	private final int port;
	private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
	private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

	TestBrowser(int port) {
		this.port = port;
	}

	static String form(String username, String password) {
		return "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
				+ "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8);
	}

	HttpResponse<String> get(String path) throws IOException, InterruptedException {
		return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
	}

	HttpResponse<String> login(String username, String password) throws IOException, InterruptedException {
		return post("/api/auth/login", form(username, password));
	}

	HttpResponse<String> post(String path, String formBody) throws IOException, InterruptedException {
		return send("POST", path, "application/x-www-form-urlencoded", formBody, true);
	}

	HttpResponse<String> postWithoutToken(String path, String formBody) throws IOException, InterruptedException {
		return send("POST", path, "application/x-www-form-urlencoded", formBody, false);
	}

	HttpResponse<String> json(String method, String path, String body) throws IOException, InterruptedException {
		return send(method, path, "application/json", body, true);
	}

	HttpResponse<String> jsonWithoutToken(String method, String path, String body)
			throws IOException, InterruptedException {
		return send(method, path, "application/json", body, false);
	}

	private HttpResponse<String> send(String method, String path, String contentType, String body, boolean withToken)
			throws IOException, InterruptedException {
		HttpRequest.Builder request = HttpRequest.newBuilder(uri(path))
				.header("Content-Type", contentType)
				.method(method, HttpRequest.BodyPublishers.ofString(body));
		if (withToken) {
			get("/api/auth/csrf");
			request.header("X-XSRF-TOKEN", csrfToken());
		}
		return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}

	private String csrfToken() {
		return cookies.getCookieStore().getCookies().stream()
				.filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
				.map(HttpCookie::getValue)
				.findFirst()
				.orElseThrow();
	}

	private URI uri(String path) {
		return URI.create("http://127.0.0.1:" + port + path);
	}

}
