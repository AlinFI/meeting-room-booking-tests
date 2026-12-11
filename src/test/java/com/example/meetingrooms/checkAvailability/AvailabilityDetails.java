package com.example.meetingrooms.checkAvailability;

import java.util.Map;

import static com.example.meetingrooms.support.ScenarioContext.DEFAULT_END;
import static com.example.meetingrooms.support.ScenarioContext.DEFAULT_START;

final class AvailabilityDetails {
    private static final String START_TIME = "startTime";
    private static final String END_TIME = "endTime";

    private AvailabilityDetails() {
    }

    static Map<String, String> interval(String start, String end) {
        return Map.of(START_TIME, start, END_TIME, end);
    }

    static Map<String, String> without(String parameter) {
        return switch (parameter) {
            case START_TIME -> Map.of(END_TIME, DEFAULT_END);
            case END_TIME -> Map.of(START_TIME, DEFAULT_START);
            default -> throw new IllegalArgumentException("Unknown query parameter: " + parameter);
        };
    }
}
