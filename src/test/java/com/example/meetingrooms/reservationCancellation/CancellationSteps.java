package com.example.meetingrooms.reservationCancellation;

import com.example.meetingrooms.makeReservation.ReservationResponseDetails;
import com.example.meetingrooms.makeReservation.ReservationScenarioState;
import com.example.meetingrooms.support.ScenarioContext;
import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;

import java.time.OffsetDateTime;

import static com.example.meetingrooms.support.ApiRequestSpec.apiSpec;
import static com.example.meetingrooms.support.HttpStatuses.OK;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CancellationSteps {
    private final ScenarioContext context;
    private final ReservationScenarioState reservationState;

    public CancellationSteps(ScenarioContext context, ReservationScenarioState reservationState) {
        this.context = context;
        this.reservationState = reservationState;
    }

    @Given("the reservation has been cancelled")
    public void reservationHasBeenCancelled() {
        cancelRememberedReservation();
        Response response = context.response();
        response.then().log().ifValidationFails().statusCode(OK.code());
        CancellationDetails.expectedReservation(reservationState.remembered()).assertMatches(response);
    }

    @When("the employee cancels reservation {int}")
    public void cancelReservation(int id) {
        cancel(id);
    }

    @When("the employee cancels the reservation")
    public void cancelRememberedReservation() {
        cancel(reservationState.remembered().id());
    }

    @Then("the cancellation response describes a {int} error")
    public void cancellationResponseDescribesError(int expectedStatus) {
        Response response = context.response();
        response.then().log().ifValidationFails()
                .statusCode(expectedStatus)
                .contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));

        JsonNode error = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(error != null && error.isObject(), () -> "Expected a JSON error object: " + response.asString());

        JsonNode status = error.path("status");
        assertTrue(status.isIntegralNumber() && status.canConvertToInt(), () -> "Expected an integer status: " + error);
        assertEquals(expectedStatus, status.intValue(), response::asString);

        JsonNode timestamp = error.path("timestamp");
        assertTrue(timestamp.isTextual(), () -> "Expected a string timestamp: " + error);
        assertDoesNotThrow(() -> OffsetDateTime.parse(timestamp.textValue()),
                () -> "Expected an offset timestamp: " + error);

        JsonNode errorName = error.path("error");
        assertTrue(errorName.isTextual() && !errorName.textValue().isBlank(), () -> "Expected a nonblank error: " + error);

        JsonNode message = error.path("message");
        assertTrue(message.isTextual() && !message.textValue().isBlank(), () -> "Expected a nonblank message: " + error);
        System.out.println("[PASS] Cancellation error response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the new booking has a different ID from the cancelled reservation")
    public void newBookingHasDifferentId() {
        assertNotEquals(reservationState.remembered().id(), reservationState.latestBooking().id(),
                context.response()::asString);
    }

    @Then("the reservation list contains only the cancelled reservation")
    public void listContainsOnlyCancelledReservation() {
        Response response = context.response();
        ReservationResponseDetails.assertListContainsExactly(response,
                CancellationDetails.expectedReservation(reservationState.remembered()));
        System.out.println("[PASS] Cancelled reservation list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the reservation list contains the cancelled reservation and the new active booking")
    public void listContainsBothReservations() {
        Response response = context.response();
        ReservationResponseDetails.assertListContainsExactly(response,
                CancellationDetails.expectedReservation(reservationState.remembered()), reservationState.latestBooking());
        System.out.println("[PASS] Rebooked reservation list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    private void cancel(long id) {
        Response response = given().spec(apiSpec())
                .pathParam("reservationId", id)
                .when().post(CancellationApiPath.CANCELLATION);
        context.setResponse(response);
    }
}
