package com.example.meetingrooms.support;

import io.cucumber.java.en.Then;

public class ResponseSteps {
    private final ScenarioContext context;

    public ResponseSteps(ScenarioContext context) {
        this.context = context;
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int status) {
        context.response().then().log().ifValidationFails().statusCode(status);
    }
}
