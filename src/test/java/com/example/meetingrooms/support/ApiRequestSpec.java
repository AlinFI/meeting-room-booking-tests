package com.example.meetingrooms.support;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import static io.restassured.config.HttpClientConfig.httpClientConfig;
import static io.restassured.config.RedirectConfig.redirectConfig;

public final class ApiRequestSpec {
    private ApiRequestSpec() {
    }

    public static RequestSpecification apiSpec() {
        String baseUrl = System.getProperty("api.baseUrl", "http://localhost:8080")
                .strip().replaceFirst("/+$", "");
        RestAssuredConfig config = RestAssuredConfig.config()
                .httpClient(httpClientConfig()
                        .setParam("http.connection.timeout", 5_000)
                        .setParam("http.socket.timeout", 10_000))
                .redirect(redirectConfig().followRedirects(false));

        return new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setAccept(ContentType.JSON)
                .setConfig(config)
                .build();
    }
}
