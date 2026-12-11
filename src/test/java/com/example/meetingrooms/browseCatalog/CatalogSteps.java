package com.example.meetingrooms.browseCatalog;

import com.example.meetingrooms.support.ScenarioContext;
import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.http.ContentType;
import io.restassured.http.Method;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.example.meetingrooms.support.ApiRequestSpec.apiSpec;
import static com.example.meetingrooms.support.HttpStatuses.OK;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CatalogSteps {
    private static final long DEFAULT_ROOM_ID = 1;

    private final ScenarioContext context;

    public CatalogSteps(ScenarioContext context) {
        this.context = context;
    }

    @Given("room {int} is in the catalog")
    public void roomIsInCatalog(int roomId) {
        assertTrue(catalogContainsRoom(roomId),
                () -> "Expected to find room " + roomId + " in " + context.response().asString());
    }

    @Given("room {int} is absent from the catalog")
    public void roomIsAbsentFromCatalog(int roomId) {
        assertFalse(catalogContainsRoom(roomId),
                () -> "Expected no room " + roomId + " in " + context.response().asString());
    }

    @When("the employee lists rooms")
    public void listRooms() {
        Response response = given().spec(apiSpec())
                .when().get(CatalogApiPath.ROOMS);
        context.setResponse(response);
    }

    @When("the employee retrieves room {int}")
    public void retrieveRoom(int roomId) {
        Response response = given().spec(apiSpec())
                .pathParam("roomId", roomId)
                .when().get(CatalogApiPath.ROOM);
        context.setResponse(response);
    }

    @When("the employee tries to change the room catalog using {word}")
    public void tryToChangeCatalog(String method) {
        Method httpMethod = Method.valueOf(method);
        RequestSpecification request = given().spec(apiSpec());
        String path = CatalogApiPath.ROOMS;
        if (httpMethod != Method.POST) {
            path = CatalogApiPath.ROOM;
            request.pathParam("roomId", DEFAULT_ROOM_ID);
        }
        if (httpMethod != Method.DELETE) {
            request.contentType(ContentType.JSON)
                    .body(RoomDetails.changeRequest());
        }

        context.setResponse(request.when().request(httpMethod, path));
    }

    @Then("the room list contains exactly these rooms:")
    public void roomListContainsExactly(DataTable data) {
        Response response = context.response();
        List<RoomDetails> actual = new ArrayList<>();
        roomList(response).forEach(room -> actual.add(RoomDetails.fromJson(room)));
        List<RoomDetails> expected = data.asMaps().stream().map(RoomDetails::fromRow).toList();
        Comparator<RoomDetails> byId = Comparator.comparingLong(RoomDetails::id);
        assertEquals(expected.stream().sorted(byId).toList(), actual.stream().sorted(byId).toList());
        System.out.println("[PASS] Room list response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the room details are:")
    public void roomDetailsAre(DataTable data) {
        Response response = context.response();
        response.then().log().ifValidationFails().contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));
        JsonNode room = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(room != null && room.isObject(), response::asString);
        assertEquals(data.asMaps().stream().map(RoomDetails::fromRow).toList(),
                List.of(RoomDetails.fromJson(room)));
        System.out.println("[PASS] Room details response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the catalog response describes a {int} error")
    public void catalogResponseDescribesError(int expectedStatus) {
        Response response = context.response();
        assertCatalogError(response, expectedStatus);
        System.out.println("[PASS] Catalog error response status code: " + response.statusCode());
        System.out.println(response.asPrettyString());
    }

    @Then("the catalog change is rejected with a {int} error")
    public void catalogChangeIsRejected(int expectedStatus) {
        assertCatalogError(context.response(), expectedStatus);
    }

    private void assertCatalogError(Response response, int expectedStatus) {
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
    }

    private boolean catalogContainsRoom(int roomId) {
        listRooms();
        Response response = context.response();
        response.then().log().ifValidationFails().statusCode(OK.code());
        for (JsonNode room : roomList(response)) {
            if (RoomDetails.readId(room) == roomId) {
                return true;
            }
        }
        return false;
    }

    private JsonNode roomList(Response response) {
        response.then().log().ifValidationFails().contentType(matchesPattern("(?i)\\s*application/json\\s*(;.*)?"));
        JsonNode rooms = response.as(JsonNode.class, ObjectMapperType.JACKSON_2);
        assertTrue(rooms != null && rooms.isArray(), () -> "Expected a JSON room list: " + response.asString());
        return rooms;
    }
}
