package com.example.meetingrooms.makeReservation;

import java.util.HashMap;
import java.util.Map;

import static com.example.meetingrooms.support.ScenarioContext.DEFAULT_END;
import static com.example.meetingrooms.support.ScenarioContext.DEFAULT_START;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ReservationRequestBody {
    static final String DEFAULT_EMAIL = "employee@example.com";
    private static final int DEFAULT_ROOM_ID = 1;

    private ReservationRequestBody() {
    }

    static Map<String, Object> payload(int roomId, String email, String start, String end) {
        return Map.of(
                "roomId", roomId,
                "employeeEmail", email,
                "startTime", start,
                "endTime", end);
    }

    static Map<String, Object> withoutField(String field) {
        Map<String, Object> payload = new HashMap<>(payload(DEFAULT_ROOM_ID, DEFAULT_EMAIL, DEFAULT_START, DEFAULT_END));
        assertTrue(payload.remove(field) != null, "Unknown request field: " + field);
        return payload;
    }
}
