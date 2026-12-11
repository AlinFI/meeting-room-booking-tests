package com.example.meetingrooms.support;

import io.restassured.response.Response;

public final class ScenarioContext {
    public static final String DEFAULT_START = "2040-06-10T10:00:00Z";
    public static final String DEFAULT_END = "2040-06-10T11:00:00Z";

    private Response response;

    public Response response() {
        return response;
    }

    public void setResponse(Response response) {
        this.response = response;
    }
}
