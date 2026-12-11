package com.example.meetingrooms.makeReservation;

import com.example.meetingrooms.support.ScenarioContext;
import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.http.ContentType;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.example.meetingrooms.makeReservation.ReservationRequestBody.DEFAULT_EMAIL;
import static com.example.meetingrooms.support.ApiRequestSpec.apiSpec;
import static com.example.meetingrooms.support.HttpStatuses.CONFLICT;
import static com.example.meetingrooms.support.HttpStatuses.CREATED;
import static com.example.meetingrooms.support.HttpStatuses.OK;
import static com.example.meetingrooms.support.HttpStatuses.describe;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ReservationSteps {
    private final ScenarioContext context;
    private final ReservationScenarioState reservationState;
    private List<Response> concurrentResponses;
    private ReservationResponseDetails successfulBooking;

    public ReservationSteps(ScenarioContext context, ReservationScenarioState reservationState) {
        this.context = context;
        this.reservationState = reservationState;
    }

    @Given("the reservation list is empty")
    public void reservationListIsEmpty() {
        listReservations();
        context.response().then().log().ifValidationFails().statusCode(OK.code());
        thereAreNoReservations();
    }

    @Given("room {int} has a reservation from {string} to {string}")
    public void roomHasReservation(int roomId, String start, String end) {
        requestReservation(roomId, DEFAULT_EMAIL, start, end);
        Response response = context.response();
        response.then().log().ifValidationFails().statusCode(CREATED.code());
        reservationState.remember(
                ReservationResponseDetails.assertActiveBooking(response, roomId, DEFAULT_EMAIL, start, end));
    }

    @When("the employee requests a reservation for room {int} as {string} from {string} to {string}")
    public void requestReservation(int roomId, String email, String start, String end) {
        Map<String, Object> payload = ReservationRequestBody.payload(roomId, email, start, end);
        context.setResponse(postReservation(payload));
    }

    @When("the employee requests a reservation without {string}")
    public void requestReservationWithoutField(String field) {
        Map<String, Object> payload = ReservationRequestBody.withoutField(field);
        context.setResponse(postReservation(payload));
    }

    @When("the employee retrieves reservation {int}")
    public void retrieveReservation(int id) {
        context.setResponse(getReservation(id));
    }

    @When("the employee retrieves the reservation")
    public void retrieveRememberedReservation() {
        context.setResponse(getReservation(reservationState.remembered().id()));
    }

    @When("the employee lists reservations")
    public void listReservations() {
        Response response = given()
                .spec(apiSpec())
                .when()
                .get(ReservationApiPath.RESERVATIONS);
        context.setResponse(response);
    }

    @When("two employees request room {int} concurrently from {string} to {string}")
    public void requestConcurrentReservations(int roomId, String start, String end) {
        List<String> emails = List.of("first.employee@example.com", "second.employee@example.com");
        ExecutorService executor = Executors.newFixedThreadPool(emails.size());
        try {
            List<CompletableFuture<Response>> requests = emails.stream()
                    .map(email -> ReservationRequestBody.payload(roomId, email, start, end))
                    .map(payload -> CompletableFuture.supplyAsync(() -> postReservation(payload), executor))
                    .toList();

            // Dispatch both requests before awaiting either response.
            CompletableFuture.allOf(requests.toArray(CompletableFuture<?>[]::new)).join();
            concurrentResponses = requests.stream().map(CompletableFuture::join).toList();
        } finally {
            executor.shutdown();
        }

        for (int index = 0; index < concurrentResponses.size(); index++) {
            Response result = concurrentResponses.get(index);
            if (result.statusCode() == CREATED.code()) {
                successfulBooking = ReservationResponseDetails.assertActiveBooking(result, roomId, emails.get(index),
                        start, end);
            }
        }
    }

    @Then("the response describes an ACTIVE reservation for room {int} booked by {string} from {string} to {string}")
    public void responseDescribesActiveReservation(int roomId, String email, String start, String end) {
        reservationState.recordBooking(
                ReservationResponseDetails.assertActiveBooking(context.response(), roomId, email, start, end));
    }

    @Then("the booking response describes an ACTIVE reservation for room {int} booked by {string} from {string} to {string}")
    public void bookingResponseDescribesActiveReservation(int roomId, String email, String start, String end) {
        responseDescribesActiveReservation(roomId, email, start, end);
        Response response = context.response();
        System.out.println("[PASS] Booking response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the reservation response describes a {int} error")
    public void reservationResponseDescribesError(int expectedStatus) {
        Response response = context.response();
        assertReservationError(response, expectedStatus);
        System.out.println("[PASS] Reservation error response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the reservation request is rejected with a {int} conflict")
    public void reservationRequestIsRejectedWithConflict(int expectedStatus) {
        assertReservationError(context.response(), expectedStatus);
    }

    @Then("the response has a different reservation ID")
    public void reservationIdIsDifferent() {
        Response response = context.response();
        long reservationId = ReservationResponseDetails.integerField(
                ReservationResponseDetails.readJson(response), "id");
        assertNotEquals(reservationState.remembered().id(), reservationId, response::asString);
        System.out.println("[PASS] Booking with a different ID response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the response has reservation ID {int}")
    public void reservationIdIs(int id) {
        Response response = context.response();
        long reservationId = ReservationResponseDetails.integerField(
                ReservationResponseDetails.readJson(response), "id");
        assertEquals(id, reservationId, response::asString);
        System.out.println("[PASS] Booking after reset response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the response describes the remembered reservation as {word}")
    public void rememberedReservationHasStatus(String status) {
        reservationState.remembered().withStatus(status).assertMatches(context.response());
    }

    @Then("the lookup returns the remembered reservation as {word}")
    public void lookupReturnsRememberedReservation(String status) {
        rememberedReservationHasStatus(status);
        Response response = context.response();
        System.out.println("[PASS] Reservation lookup response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("there are no reservations")
    public void thereAreNoReservations() {
        Response response = context.response();
        assertEquals(0, ReservationResponseDetails.readList(response).size(), response::asString);
    }

    @Then("the reservation list contains no bookings")
    public void reservationListContainsNoBookings() {
        thereAreNoReservations();
        Response response = context.response();
        System.out.println("[PASS] Empty reservation list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the reservation list contains only the remembered reservation with status {word}")
    public void listContainsOnlyRememberedReservation(String status) {
        Response response = context.response();
        ReservationResponseDetails.assertListContainsExactly(response,
                reservationState.remembered().withStatus(status));
        System.out.println("[PASS] Reservation list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("one booking succeeds and one is rejected as a conflict")
    public void onlyOneConcurrentBookingSucceeds() {
        List<Integer> statuses = concurrentResponses.stream().map(Response::statusCode).sorted().toList();
        assertEquals(List.of(CREATED.code(), CONFLICT.code()), statuses,
                () -> concurrentResponses.stream()
                        .map(response -> "HTTP %s: %s".formatted(describe(response.statusCode()), response.asString()))
                        .toList().toString());
        Response conflict = concurrentResponses.stream()
                .filter(result -> result.statusCode() == CONFLICT.code()).findFirst().orElseThrow();
        assertReservationError(conflict, CONFLICT.code());
    }

    @Then("the reservation list contains only the successful booking")
    public void listContainsOnlySuccessfulBooking() {
        Response response = context.response();
        ReservationResponseDetails.assertListContainsExactly(response, successfulBooking);
        System.out.println("[PASS] Concurrent booking list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    private static void assertReservationError(Response response, int expectedStatus) {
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
    }

    private static Response postReservation(Map<String, Object> payload) {
        return given()
                .spec(apiSpec())
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(ReservationApiPath.RESERVATIONS);
    }

    private static Response getReservation(long reservationId) {
        return given()
                .spec(apiSpec())
                .pathParam("reservationId", reservationId)
                .when()
                .get(ReservationApiPath.RESERVATION);
    }
}
