package com.example.meetingrooms.checkAvailability;

import com.example.meetingrooms.support.ScenarioContext;
import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;

import java.time.OffsetDateTime;
import java.util.Map;

import static com.example.meetingrooms.support.ApiRequestSpec.apiSpec;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AvailabilitySteps {
    private static final long DEFAULT_ROOM_ID = 1;

    private final ScenarioContext context;

    public AvailabilitySteps(ScenarioContext context) {
        this.context = context;
    }

    @When("the employee checks availability for room {int} from {string} to {string}")
    public void checkAvailability(int roomId, String start, String end) {
        checkAvailability(roomId, AvailabilityDetails.interval(start, end));
    }

    @When("the employee checks availability without {word}")
    public void checkAvailabilityWithout(String parameter) {
        checkAvailability(DEFAULT_ROOM_ID, AvailabilityDetails.without(parameter));
    }

    @Then("the availability response shows room {int} is {word}")
    public void availabilityShows(int roomId, String availability) {
        Response response = context.response();
        boolean expected = switch (availability) {
            case "available" -> true;
            case "unavailable" -> false;
            default -> throw new IllegalArgumentException("Unknown availability: " + availability);
        };
        assertAvailability(response, roomId, expected);
        System.out.println("[PASS] Availability response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("room {int} is shown as available for that interval")
    public void roomIsShownAsAvailable(int roomId) {
        assertAvailability(context.response(), roomId, true);
    }

    @Then("the availability check did not create a reservation")
    public void availabilityCheckDidNotCreateReservation() {
        Response response = context.response();
        response.then().log().ifValidationFails().contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));
        JsonNode reservations = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(reservations != null && reservations.isArray(), () -> "Expected a reservation list: " + response.asString());
        assertEquals(0, reservations.size(), response::asString);
        System.out.println("[PASS] Reservation list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the availability response describes a {int} error")
    public void availabilityResponseDescribesError(int expectedStatus) {
        Response response = context.response();
        response.then().log().ifValidationFails()
                .statusCode(expectedStatus)
                .contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));

        JsonNode body = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(body != null && body.isObject(), () -> "Expected a JSON error object: " + response.asString());
        JsonNode status = body.path("status");
        assertTrue(status.isIntegralNumber() && status.canConvertToInt(), () -> "Expected integer status: " + body);
        assertEquals(expectedStatus, status.intValue(), response::asString);
        JsonNode timestamp = body.path("timestamp");
        assertTrue(timestamp.isTextual(), () -> "Expected a timestamp string: " + body);
        assertDoesNotThrow(() -> OffsetDateTime.parse(timestamp.textValue()), response::asString);
        JsonNode error = body.path("error");
        assertTrue(error.isTextual() && !error.textValue().isBlank(), () -> "Expected nonblank error: " + body);
        JsonNode message = body.path("message");
        assertTrue(message.isTextual() && !message.textValue().isBlank(), () -> "Expected nonblank message: " + body);
        System.out.println("[PASS] Availability error response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    private void assertAvailability(Response response, int roomId, boolean expected) {
        response.then().log().ifValidationFails().contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));
        JsonNode body = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(body != null && body.isObject(), response::asString);
        JsonNode actualRoomId = body.path("roomId");
        assertTrue(actualRoomId.isIntegralNumber() && actualRoomId.canConvertToLong(),
                () -> "Expected integer roomId: " + body);
        assertEquals(roomId, actualRoomId.longValue(), response::asString);
        JsonNode available = body.path("available");
        assertTrue(available.isBoolean(), "Expected a boolean availability value: " + body);
        assertEquals(expected, available.booleanValue(), response::asString);
    }

    private void checkAvailability(long roomId, Map<String, String> query) {
        Response response = given().spec(apiSpec())
                .pathParam("roomId", roomId)
                .queryParams(query)
                .when().get(AvailabilityApiPath.AVAILABILITY);
        context.setResponse(response);
    }
}
