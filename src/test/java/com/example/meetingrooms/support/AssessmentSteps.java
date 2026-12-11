package com.example.meetingrooms.support;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import static com.example.meetingrooms.support.ApiRequestSpec.apiSpec;
import static com.example.meetingrooms.support.HttpStatuses.OK;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;

public class AssessmentSteps {
    private static final String RESET_PATH = "/api/test/reset";

    private final ScenarioContext context;

    public AssessmentSteps(ScenarioContext context) {
        this.context = context;
    }

    @Before
    public void resetAssessmentData() {
        Response response = given()
                .spec(apiSpec())
                .when()
                .post(RESET_PATH);
        context.setResponse(response);
        assessmentDataHasBeenReset();
    }

    @Given("the assessment data has been reset")
    public void assessmentDataHasBeenReset() {
        context.response().then()
                .log().ifValidationFails()
                .statusCode(OK.code())
                .contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"))
                .body("status", equalTo("RESET_COMPLETED"));
    }

    @When("the assessment data is reset")
    public void employeeResetsAssessmentData() {
        resetAssessmentData();
    }
}
