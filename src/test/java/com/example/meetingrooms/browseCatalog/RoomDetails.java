package com.example.meetingrooms.browseCatalog;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

record RoomDetails(long id, String name, long capacity, String location) {
    static Map<String, Object> changeRequest() {
        return Map.of("name", "New room", "capacity", 6, "location", "Floor 1");
    }

    static RoomDetails fromJson(JsonNode json) {
        return new RoomDetails(readId(json), textField(json, "name"), integerField(json, "capacity"),
                textField(json, "location"));
    }

    static long readId(JsonNode json) {
        return integerField(json, "id");
    }

    static RoomDetails fromRow(Map<String, String> row) {
        return new RoomDetails(Long.parseLong(row.get("id")), row.get("name"), Long.parseLong(row.get("capacity")),
                row.get("location"));
    }

    private static long integerField(JsonNode json, String name) {
        JsonNode value = json.path(name);
        assertTrue(value.isIntegralNumber() && value.canConvertToLong(),
                () -> "Expected integer " + name + " in room: " + json);
        return value.longValue();
    }

    private static String textField(JsonNode json, String name) {
        JsonNode value = json.path(name);
        assertTrue(value.isTextual(), () -> "Expected string " + name + " in room: " + json);
        return value.textValue();
    }
}
