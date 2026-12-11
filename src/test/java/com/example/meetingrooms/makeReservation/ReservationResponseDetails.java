package com.example.meetingrooms.makeReservation;

import com.fasterxml.jackson.databind.JsonNode;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public record ReservationResponseDetails(long id, long roomId, String email, Instant start, Instant end, String status) {
    private static ReservationResponseDetails fromJson(JsonNode json) {
        return new ReservationResponseDetails(integerField(json, "id"), integerField(json, "roomId"),
                textField(json, "employeeEmail"), utcInstant(json, "startTime"), utcInstant(json, "endTime"),
                textField(json, "status"));
    }

    public ReservationResponseDetails withStatus(String newStatus) {
        return new ReservationResponseDetails(id, roomId, email, start, end, newStatus);
    }

    public void assertMatches(Response response) {
        assertEquals(this, fromJson(readJson(response)), response::asString);
    }

    public static void assertListContainsExactly(Response response, ReservationResponseDetails... expected) {
        List<ReservationResponseDetails> actual = new ArrayList<>();
        readList(response).forEach(reservation -> actual.add(fromJson(reservation)));
        Comparator<ReservationResponseDetails> byId = Comparator.comparingLong(ReservationResponseDetails::id);
        assertEquals(List.of(expected).stream().sorted(byId).toList(), actual.stream().sorted(byId).toList(),
                response::asString);
    }

    static ReservationResponseDetails assertActiveBooking(
            Response response, long roomId, String email, String start, String end) {
        ReservationResponseDetails actual = fromJson(readJson(response));
        assertTrue(actual.id() > 0, () -> "Expected a generated reservation ID: " + response.asString());
        ReservationResponseDetails expected = new ReservationResponseDetails(actual.id(), roomId, email,
                OffsetDateTime.parse(start).toInstant(), OffsetDateTime.parse(end).toInstant(), "ACTIVE");
        assertEquals(expected, actual, response::asString);
        return actual;
    }

    static JsonNode readJson(Response response) {
        response.then().log().ifValidationFails().contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));
        JsonNode body = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(body != null && !body.isMissingNode(), () -> "Empty JSON response: " + response.asString());
        return body;
    }

    static JsonNode readList(Response response) {
        JsonNode list = readJson(response);
        assertTrue(list.isArray(), () -> "Expected a reservation list: " + response.asString());
        return list;
    }

    static long integerField(JsonNode json, String name) {
        JsonNode value = json.path(name);
        assertTrue(value.isIntegralNumber() && value.canConvertToLong(), () -> "Expected integer " + name + ": " + json);
        return value.longValue();
    }

    private static String textField(JsonNode json, String name) {
        JsonNode value = json.path(name);
        assertTrue(value.isTextual(), () -> "Expected string " + name + ": " + json);
        return value.textValue();
    }

    private static Instant utcInstant(JsonNode json, String field) {
        String value = textField(json, field);
        OffsetDateTime timestamp = assertDoesNotThrow(() -> OffsetDateTime.parse(value), field + " in " + json);
        assertEquals(ZoneOffset.UTC, timestamp.getOffset(), field + " must be in UTC: " + json);
        return timestamp.toInstant();
    }
}
