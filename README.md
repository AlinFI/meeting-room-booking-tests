# Meeting Room Booking API tests

This Maven project exercises the supplied Meeting Room Booking API over HTTP using Java, Cucumber, REST Assured, and JUnit Platform.

## Assignment requirements

- Build an automated REST API test project with Java, Maven, and Cucumber. Describe observable business behavior in Gherkin and implement the HTTP interactions and assertions in Java. Test the supplied application as delivered.
- Make the tests repeatable and independent of execution order. The assessment reset endpoint can be used to set up test data.
- Make the API base URL configurable and default it to `http://localhost:8080`.
- Document the prerequisites, Maven command, and report locations so a reviewer can run the suite against a fresh application instance.
- Record clarification questions, reasonable assumptions, and known gaps or limitations. Clarify unspecified behavior or document an assumption.
- Submit the Maven project by email as a GitHub link or an attachment. AI assistance is allowed, and the candidate should be able to explain and modify the solution.

## Functional requirements covered

| Area | Expected behavior | Scenarios |
| --- | --- | --- |
| Room catalog | List and retrieve the fixed room catalog. The catalog is read-only. | [Rooms](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature) |
| Availability | Apply the same interval validation as booking. Return the room ID and a boolean based on active bookings without creating a reservation. | [Availability](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature) |
| Reservations | Accept bookings for an existing room with a valid employee email and offset timestamps. The end must follow the start, and the duration must be 15 minutes to 4 hours inclusive. Return HTTP 201 with a unique ID, `ACTIVE` status, and UTC timestamps. Reject overlapping active bookings for the same room, including concurrent requests. Allow adjacent bookings and overlapping bookings in different rooms. Support listing and retrieving reservations. | [Reservations](src/test/resources/features/makeReservation/meetingRoomReservations.feature) |
| Cancellation | Return HTTP 200 with `CANCELLED` status. Keep the reservation visible in retrieval and listing, and release the room for the interval. | [Cancellation](src/test/resources/features/reservationCancellation/reservationCancellation.feature) |
| Errors and reset | Return JSON errors containing `timestamp`, `status`, `error`, and `message`. Use HTTP 400 for invalid input, 404 for missing resources, and 409 for booking conflicts. Reset clears reservations and restores the next reservation ID to `1`. | [Reservations](src/test/resources/features/makeReservation/meetingRoomReservations.feature), [Availability](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature) |

See the [requirement-to-test mapping](#requirement-to-test-mapping) for the exact scenarios, individual examples, and expected results.

## Prerequisites

- JDK 17 or newer. The included Maven Wrapper uses Maven 3.10.2. The first run downloads Maven and the project dependencies.
- Docker with Compose v2 and the original `candidate` package to start a local API instance. The supplied Compose configuration uses port 8080.

## Start the supplied API

Keep the `candidate` package beside this test project or adjust the relative path in the commands. Use `linux-arm64` for an ARM64 Docker host such as an Apple Silicon Mac. Use `linux-amd64` for an AMD64 Docker host. Run `docker info --format '{{.Architecture}}'` if you need to check.

From the test project directory, start the ARM64 image with the following commands. Substitute `linux-amd64` on an AMD64 host.

```sh
(
  cd ../candidate/linux-arm64 &&
  docker load -i meeting-room-booking-aut.tar &&
  docker compose up --build -d
)
```

Wait for `curl --fail http://localhost:8080/api/rooms` to return the room catalog. If the endpoint is unavailable, run `docker compose ps` and `docker compose logs` in the same architecture folder. Run `docker compose down` from that folder when finished. The candidate package also documents startup, reset, and troubleshooting. Application README in the supplied `candidate/README.md`

### Run the supplied JAR on Apple Silicon

The suite was verified on macOS with the unchanged executable JAR from the supplied ARM64 image and Temurin JDK 25. For the supplied ARM64 image tagged `1.0.0-arm64`, the commands below extract that JAR and run it on port 8080. Use JDK 21 or newer for this option. Stop the foreground process with Ctrl+C.

```sh
aut_dir=$(mktemp -d)
tar -xOf ../candidate/linux-arm64/meeting-room-booking-aut.tar \
  blobs/sha256/30af1afa44a1591667b9cc1f3e0e5ffe99364c214c5a390e3ca62b2a4c4ee110 \
  | tar -xf - -C "$aut_dir" app/app.jar
java -jar "$aut_dir/app/app.jar" --server.address=127.0.0.1
```

## Run the tests

From the directory containing `pom.xml`, run the suite against the default URL `http://localhost:8080`.

```sh
./mvnw clean test
```

In Windows PowerShell, use `.\mvnw.cmd clean test`. With Maven 3.9 or newer already installed, you can also use `mvn clean test`.

Set `api.baseUrl` to the server origin for an assessment instance on a different host or port. Use `cucumber.filter.tags` to run a subset.

```sh
./mvnw clean test -Dapi.baseUrl=http://127.0.0.1:8081
./mvnw clean test -Dcucumber.filter.tags=@reservations
```

Maven prints the result in the terminal and returns a failing exit code if any scenario fails. Open `target/cucumber-report.html` for scenario and step results. Machine-readable Cucumber results are in `target/cucumber-report.json`, with Maven test reports in `target/surefire-reports/`.

Download the [HTML report from the submission run](reports/meeting-room-booking-report.html) and open it in a browser.

The final Java assertion in each passing scenario prints a `[PASS]` line with the response status and the formatted body. Each Scenario Outline example produces its own entry.

IntelliJ's feature and example play buttons can launch a run using `cucumber.features`. For that launch, the `cucumber-feature-selection` Maven profile records the selected scenarios in Surefire's count. Cucumber's discovery warning describes the feature selection method.

### Open the HTML report automatically on macOS

Run the script from IntelliJ's Terminal or any terminal in the project directory.

```sh
# Full suite
./run-tests-with-report.sh

# Cancellation feature
./run-tests-with-report.sh -Dcucumber.filter.tags=@cancellation

# One scenario by name
./run-tests-with-report.sh '-Dcucumber.filter.name=^A cancelled reservation remains visible$'
```

The script opens the generated HTML report in your browser when Maven finishes, including when a scenario fails. It returns Maven's exit code.

## Project layout

- `RunCucumberTest` is the JUnit Platform suite that discovers the Gherkin features. `junit-platform.properties` configures step discovery, serial execution, and report output. [Suite runner](src/test/java/com/example/meetingrooms/RunCucumberTest.java) · [Cucumber configuration](src/test/resources/junit-platform.properties)
- `src/test/resources/features` contains the Gherkin scenarios in booking workflow order. [Feature files](src/test/resources/features)
- Each Java workflow package shares its name with the corresponding feature folder. The package keeps its named REST endpoints, Cucumber steps, and request data together.

| Java package and feature folder | API path | Cucumber steps | Test data |
| --- | --- | --- | --- |
| `browseCatalog` | `CatalogApiPath` | `CatalogSteps` | `RoomDetails` |
| `checkAvailability` | `AvailabilityApiPath` | `AvailabilitySteps` | `AvailabilityDetails` |
| `makeReservation` | `ReservationApiPath` | `ReservationSteps` | `ReservationRequestBody`, `ReservationResponseDetails` |
| `reservationCancellation` | `CancellationApiPath` | `CancellationSteps` | `CancellationDetails` (expected response) |

The [`support` package](src/test/java/com/example/meetingrooms/support) holds the REST Assured request configuration, HTTP status descriptions, reset hook, common status step, and scenario context. Each workflow's step class checks its own error responses, including the HTTP status, JSON status, timestamp, error, and message. PicoContainer gives the step classes access to the same `ScenarioContext` within each scenario. `ReservationScenarioState` keeps the original reservation and the latest tested booking available to reservation and cancellation steps.

To trace a booking, start with the reservation feature. `ReservationSteps` builds the JSON body from `ReservationRequestBody` and sends it to `ReservationApiPath.RESERVATIONS`. The `Then` steps check the HTTP status and use `ReservationResponseDetails` to verify the booking, including the generated ID and UTC timestamps. The concurrent booking scenario submits the same POST on two threads before waiting for the results. [Reservation feature](src/test/resources/features/makeReservation/meetingRoomReservations.feature) · [Reservation steps](src/test/java/com/example/meetingrooms/makeReservation/ReservationSteps.java)

## Test isolation and assumptions

- Use a dedicated assessment instance. Before each scenario, the suite calls `POST /api/test/reset` to clear all reservations and checks its acknowledgment. Each scenario creates the reservations it needs. Cucumber runs scenarios serially, so use separate API instances for simultaneous suite runs.
- The concurrency scenario dispatches two requests together, checks that one succeeds and one returns a conflict, and verifies that the API persisted only the successful booking. The server controls exact arrival and scheduling, so this check samples one pair of requests per run.
- Tests use fixed dates in 2040. They assume the API accepts these future dates. Collection checks use the contents of the response independently of ordering. Error checks use the documented shape and status codes, with an offset timestamp as declared in OpenAPI. Exact message wording is unspecified.
- The application specification describes the room catalog as read-only. The suite assumes that add, edit, and removal requests return HTTP 405.
- Clarify whether the application allows past reservations, how it responds when a reservation is cancelled twice, whether either list has a guaranteed sort order, and which email formats are accepted beyond the examples in the suite.

## Requirement-to-test mapping

### Assignment requirements and project evidence

The assignment requirements describe how to build, run, and submit the suite. This table maps each requirement to where a reviewer can verify it. Assignment requirements in the supplied `candidate/REQUIREMENTS.md`

| Assignment requirement | Project evidence |
| --- | --- |
| Build an automated REST API suite with Java, Maven, and Cucumber. | The [Maven project](pom.xml) configures the dependencies. [RunCucumberTest](src/test/java/com/example/meetingrooms/RunCucumberTest.java) runs the features through JUnit Platform. |
| Describe observable behavior in Gherkin and implement HTTP calls and assertions in Java. | The [feature files](src/test/resources/features) describe the behavior. Each row in the scenario tables points to a specific scenario or example. The Java step classes listed in [Project layout](#project-layout) send the requests and check the replies. |
| Test the application as delivered. | The suite sends HTTP requests to the separately started, supplied application. The [startup instructions](#start-the-supplied-api) cover the original Docker image and its executable JAR. |
| Make tests repeatable and independent of execution order. | The [reset hook](src/test/java/com/example/meetingrooms/support/AssessmentSteps.java) runs before every scenario. Scenarios create their own bookings as needed. [Resetting assessment data clears reservations and resets the next ID](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L131) verifies the reset itself. |
| Make the API base URL configurable, with `http://localhost:8080` as the default. | [ApiRequestSpec](src/test/java/com/example/meetingrooms/support/ApiRequestSpec.java) reads `api.baseUrl` and supplies the default. The [run instructions](#run-the-tests) show the override command. |
| Document the prerequisites, Maven command, and reports for a reviewer using a fresh instance. | [Prerequisites](#prerequisites), [Start the supplied API](#start-the-supplied-api), and [Run the tests](#run-the-tests) cover setup, execution, and report locations. |
| Record clarification questions, reasonable assumptions, and known limitations. | The [test isolation and assumptions](#test-isolation-and-assumptions) section records the open questions and assumptions used by the tests. |
| Submit the Maven project by email as a GitHub link or attachment. | Candidate submission step. Email the project link or the Maven project ZIP as an attachment. |
| Be able to explain and modify the solution. AI assistance is permitted. | Use the [project layout](#project-layout) and the scenario links below to trace a Gherkin step to its Java implementation. Explaining and modifying the suite is part of the candidate review. |

### How to read the scenario mapping

Each row maps one runnable scenario to the application requirement it exercises and the assertions that establish the result. For a Scenario Outline, the link points to its individual Examples row. There are 59 rows across the four workflows. The shortened times shown in the tables all refer to 10 June 2040. Application specification in the supplied `candidate/APPLICATION_SPECS.md`

Where a row says **JSON error**, the Java step checks the HTTP code, an `application/json` object, the matching numeric JSON `status`, a parseable offset `timestamp`, and nonblank `error` and `message` strings.

### Room catalog

Catalog requirements in the supplied `candidate/APPLICATION_SPECS.md` · [Java step definitions](src/test/java/com/example/meetingrooms/browseCatalog/CatalogSteps.java)

The read-only requirement comes from the application specification. The expected HTTP `405` for write attempts is a documented assumption.

| Scenario or example | Requirement | What the test checks |
| --- | --- | --- |
| [An employee can find all meeting rooms and their details](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L4) | List the fixed room catalog | After reset, `GET /api/rooms` returns HTTP `200` and exactly Atlas, Orion, and Phoenix with their specified IDs, names, capacities, and locations. |
| [An employee can look up a room by ID](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L14) | Retrieve a room by ID | `GET /api/rooms/2` returns HTTP `200` and Orion with ID `2`, capacity `8`, and location `Floor 2`. |
| [A lookup for a missing room returns a JSON error](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L22) | Return HTTP `404` and the JSON error format for a missing room | Looking up room `999` returns HTTP `404` and the expected JSON error fields. |
| [An employee cannot add a room](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L41) | Keep the catalog read-only for room creation | `POST /api/rooms` returns an HTTP `405` JSON error. A subsequent list returns HTTP `200` and all three original room records. |
| [An employee cannot replace a room](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L42) | Keep the catalog read-only for room replacement | `PUT /api/rooms/1` returns an HTTP `405` JSON error. A subsequent list returns HTTP `200` and all three original room records. |
| [An employee cannot partially edit a room](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L43) | Keep the catalog read-only for partial edits | `PATCH /api/rooms/1` returns an HTTP `405` JSON error. A subsequent list returns HTTP `200` and all three original room records. |
| [An employee cannot remove a room](src/test/resources/features/browseCatalog/meetingRoomCatalog.feature#L44) | Keep the catalog read-only for room removal | `DELETE /api/rooms/1` returns an HTTP `405` JSON error. A subsequent list returns HTTP `200` and all three original room records. |

### Availability

Availability requirements in the supplied `candidate/APPLICATION_SPECS.md` · [Java step definitions](src/test/java/com/example/meetingrooms/checkAvailability/AvailabilitySteps.java)

| Scenario or example | Requirement | What the test checks |
| --- | --- | --- |
| [Checking a free room does not create a reservation](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L4) | Return availability without creating a reservation | The unbooked interval returns HTTP `200`, `roomId: 1`, and boolean `available: true`. Listing reservations afterward returns HTTP `200` and an empty array. |
| [An employee checks a partially overlapping interval while Atlas is booked](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L21) | An overlapping active booking makes the same room unavailable | With Atlas booked from 10:00 to 11:00 UTC, checking 10:45 to 11:15 UTC returns HTTP `200`, `roomId: 1`, and `available: false`. |
| [An employee checks the same instants with an offset while Atlas is booked](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L22) | Compare actual instants across offsets | Checking 13:00 to 14:00 at `+03:00` matches the active 10:00 to 11:00 UTC booking and returns HTTP `200`, `roomId: 1`, and `available: false`. |
| [An employee checks an interval ending at the booking while Atlas is booked](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L23) | Treat an interval ending at the next booking's start as available | Checking 09:00 to 10:00 UTC before the 10:00 to 11:00 booking returns HTTP `200`, `roomId: 1`, and `available: true`. |
| [An employee checks an interval starting at its end while Atlas is booked](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L24) | Treat an interval starting at the previous booking's end as available | Checking 11:00 to 12:00 UTC after the 10:00 to 11:00 booking returns HTTP `200`, `roomId: 1`, and `available: true`. |
| [An employee checks another room at the same time while Atlas is booked](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L25) | Evaluate availability for the requested room | While Atlas is booked from 10:00 to 11:00 UTC, checking Orion for the same interval returns HTTP `200`, `roomId: 2`, and `available: true`. |
| [A cancelled reservation does not affect room availability](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L27) | Only active reservations affect availability | After cancelling Atlas's booking, checking the same interval returns HTTP `200`, `roomId: 1`, and `available: true`. |
| [An availability check accepts the minimum booking duration](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L42) | Accept the inclusive 15-minute minimum | Checking exactly 15 minutes returns HTTP `200`, `roomId: 1`, and `available: true`. |
| [An availability check accepts the maximum booking duration](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L43) | Accept the inclusive four-hour maximum | Checking exactly four hours returns HTTP `200`, `roomId: 1`, and `available: true`. |
| [An availability check rejects an interval below 15 minutes](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L52) | Reject intervals shorter than 15 minutes | Checking 14 minutes and 59 seconds returns an HTTP `400` JSON error. |
| [An availability check rejects an interval above four hours](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L53) | Reject intervals longer than four hours | Checking four hours and one second returns an HTTP `400` JSON error. |
| [An availability check rejects equal start and end times](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L54) | Require the start to be strictly earlier than the end | Identical start and end timestamps return an HTTP `400` JSON error. |
| [An availability check rejects an end time before the start](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L55) | Require the start to be strictly earlier than the end | An end timestamp one hour before the start returns an HTTP `400` JSON error. |
| [An availability check rejects a start time without an offset](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L56) | Require an offset on the start timestamp | A start timestamp missing its offset returns an HTTP `400` JSON error. |
| [An availability check rejects an end time without an offset](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L57) | Require an offset on the end timestamp | An end timestamp missing its offset returns an HTTP `400` JSON error. |
| [An availability check rejects a malformed end time](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L58) | Require a valid end timestamp | An end value of `not-a-timestamp` returns an HTTP `400` JSON error. |
| [Checking availability for a missing room returns a JSON error](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L60) | Return HTTP `404` and the JSON error format for a missing room | Checking room `999` with an otherwise valid interval returns an HTTP `404` JSON error. |
| [An availability check requires startTime](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L72) | Require the `startTime` query parameter | Leaving out `startTime` while supplying `endTime` returns an HTTP `400` JSON error. |
| [An availability check requires endTime](src/test/resources/features/checkAvailability/meetingRoomAvailability.feature#L73) | Require the `endTime` query parameter | Leaving out `endTime` while supplying `startTime` returns an HTTP `400` JSON error. |

### Reservations

Reservation requirements in the supplied `candidate/APPLICATION_SPECS.md` · Reset requirements in the supplied `candidate/APPLICATION_SPECS.md` · [Java step definitions](src/test/java/com/example/meetingrooms/makeReservation/ReservationSteps.java)

| Scenario or example | Requirement | What the test checks |
| --- | --- | --- |
| [An employee can book a room and receives the reservation in UTC](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L5) | Accept an existing room, a valid email, and offset timestamps. Return a generated ID and an active booking with UTC times. | Books room 1 for `sam@example.com` from `12:00+02:00` to `14:30+03:30`. Expects HTTP `201`, a positive integer ID, matching room and email, `ACTIVE`, and `10:00Z` to `11:00Z`. |
| [An employee can retrieve a reservation by its assigned ID](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L11) | Retrieve a reservation by ID. | Creates a booking and fetches its assigned ID. Expects HTTP `200` and the same reservation details with `ACTIVE` status. |
| [An employee can list active reservations](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L17) | List reservations. | Creates one reservation. Expects HTTP `200` and a list containing exactly that `ACTIVE` reservation. |
| [An employee can list reservations when none exist](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L23) | List reservations when the store is empty. | After reset, expects HTTP `200` and an empty reservation array. |
| [An employee can book for the 15-minute minimum](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L37) | Accept exactly 15 minutes. | Books `10:00Z` to `10:15Z`. Expects HTTP `201` and a matching `ACTIVE` reservation. |
| [An employee can book for the four-hour maximum](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L38) | Accept exactly 4 hours. | Books `10:00Z` to `14:00Z`. Expects HTTP `201` and a matching `ACTIVE` reservation. |
| [A booking rejects a duration below the minimum](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L47) | Reject durations below 15 minutes. | Requests 14 minutes and 59 seconds. Expects an HTTP `400` JSON error. |
| [A booking rejects a duration above the maximum](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L48) | Reject durations above 4 hours. | Requests 4 hours and 1 second. Expects an HTTP `400` JSON error. |
| [A booking rejects equal start and end times](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L49) | Require the end to be strictly later than the start. | Uses `10:00Z` for both timestamps. Expects an HTTP `400` JSON error. |
| [A booking rejects an end time before the start time](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L50) | Require the end to be strictly later than the start. | Uses `11:00Z` as the start and `10:00Z` as the end. Expects an HTTP `400` JSON error. |
| [A booking rejects a start time without an offset](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L51) | Require an offset on the start timestamp. | Sends a start timestamp without an offset and a valid UTC end. Expects an HTTP `400` JSON error. |
| [A booking rejects an end time without an offset](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L52) | Require an offset on the end timestamp. | Sends a valid UTC start and an end timestamp without an offset. Expects an HTTP `400` JSON error. |
| [A booking rejects an email with no domain](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L61) | Require a valid employee email. | Sends `sam` as the email. Expects an HTTP `400` JSON error. |
| [A booking rejects a blank email](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L62) | Require a nonblank employee email. | Sends an empty email string. Expects an HTTP `400` JSON error. |
| [A booking requires roomId](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L71) | Require a room ID in the booking request. | Omits only `roomId` from the JSON body. Expects an HTTP `400` JSON error. |
| [A booking requires employeeEmail](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L72) | Require an employee email in the booking request. | Omits only `employeeEmail` from the JSON body. Expects an HTTP `400` JSON error. |
| [A booking requires startTime](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L73) | Require a start timestamp in the booking request. | Omits only `startTime` from the JSON body. Expects an HTTP `400` JSON error. |
| [A booking requires endTime](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L74) | Require an end timestamp in the booking request. | Omits only `endTime` from the JSON body. Expects an HTTP `400` JSON error. |
| [A booking for a missing room is rejected](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L76) | Require the room ID to exist. | Attempts to book room `9999`, which is absent from the catalog. Expects an HTTP `404` JSON error. |
| [An employee cannot retrieve a reservation that does not exist](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L81) | Return HTTP `404` when a reservation ID is missing. | Looks up reservation `9999` with an empty reservation list. Expects an HTTP `404` JSON error. |
| [An existing reservation blocks a request that starts before it for the same room](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L96) | Reject an overlap at the start of an active booking for the same room. | Requests `09:30Z–10:30Z` against `10:00Z–11:00Z`. Expects an HTTP `409` JSON error and an HTTP `200` list containing only the original `ACTIVE` booking. |
| [An existing reservation blocks a request that ends after it for the same room](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L97) | Reject an overlap at the end of an active booking for the same room. | Requests `10:30Z–11:30Z` against `10:00Z–11:00Z`. Expects an HTTP `409` JSON error and an HTTP `200` list containing only the original `ACTIVE` booking. |
| [An existing reservation blocks a request fully within it for the same room](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L98) | Reject a booking contained in an active booking for the same room. | Requests `10:15Z–10:45Z` inside `10:00Z–11:00Z`. Expects an HTTP `409` JSON error and an HTTP `200` list containing only the original `ACTIVE` booking. |
| [An existing reservation blocks a request fully containing it for the same room](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L99) | Reject a booking that contains an active booking for the same room. | Requests `09:30Z–11:30Z` around `10:00Z–11:00Z`. Expects an HTTP `409` JSON error and an HTTP `200` list containing only the original `ACTIVE` booking. |
| [An existing reservation blocks the same instants with other offsets for the same room](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L100) | Compare actual instants when checking for conflicts. | Requests `12:00+02:00` to `06:00-05:00`, equivalent to the original `10:00Z–11:00Z`. Expects an HTTP `409` JSON error and an HTTP `200` list containing only the original `ACTIVE` booking. |
| [Adjacent bookings are allowed in the same room (earlier slot)](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L111) | Allow bookings that touch at a boundary and give them distinct IDs. | Books `09:00Z–10:00Z` before an existing `10:00Z–11:00Z` booking. Expects HTTP `201`, matching `ACTIVE` details, and a different ID. |
| [Adjacent bookings are allowed in the same room (later slot)](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L112) | Allow bookings that touch at a boundary and give them distinct IDs. | Books `11:00Z–12:00Z` after an existing `10:00Z–11:00Z` booking. Expects HTTP `201`, matching `ACTIVE` details, and a different ID. |
| [Different rooms can be reserved for the same time](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L114) | Allow overlaps across different rooms and give bookings distinct IDs. | Books room 2 for the same `10:00Z–11:00Z` interval already booked in room 1. Expects HTTP `201`, matching `ACTIVE` details for room 2, and a different ID. |
| [Concurrent requests for the same room and time allow only one booking](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L122) | Prevent double-booking when requests arrive concurrently. | Two employees request room 1 for `10:00Z–11:00Z`. Expects one HTTP `201` with matching `ACTIVE` details, one HTTP `409` JSON error, and an HTTP `200` list containing only the winning booking. |
| [Resetting assessment data clears reservations and resets the next ID](src/test/resources/features/makeReservation/meetingRoomReservations.feature#L131) | Restore an empty reservation list and restart reservation IDs at 1. | Creates a booking and resets. Expects HTTP `200` with `RESET_COMPLETED`, an HTTP `200` empty list, and HTTP `201` with ID `1` for the next booking. |

### Cancellation

Cancellation requirements in the supplied `candidate/APPLICATION_SPECS.md` · [Java step definitions](src/test/java/com/example/meetingrooms/reservationCancellation/CancellationSteps.java)

| Scenario or example | Requirement | What the test checks |
| --- | --- | --- |
| [A cancelled reservation remains visible](src/test/resources/features/reservationCancellation/reservationCancellation.feature#L5) | Return a cancelled reservation and keep it retrievable and listed. | Cancels an active booking. The cancellation and subsequent lookup both return HTTP `200` with the original booking details and `CANCELLED` status. Listing returns HTTP `200` and only that cancelled record. |
| [The released time can be booked again](src/test/resources/features/reservationCancellation/reservationCancellation.feature#L17) | A cancelled booking releases its room and remains visible in the list. | Cancels the booking for room `1` from `10:00Z` to `11:00Z` and rebooks the same slot. Expects HTTP `201` with an `ACTIVE` booking and a different ID. Listing returns HTTP `200` with exactly the original cancelled booking and the new active one. |
| [An employee cannot cancel a reservation that does not exist](src/test/resources/features/reservationCancellation/reservationCancellation.feature#L28) | Return HTTP `404` for cancellation of a missing reservation. | With the reservation list empty, cancelling reservation `9999` returns an HTTP `404` JSON error. |

### Application coverage notes

- The suite sends its requests without signing in, as described in the application specification.
- The room catalog, empty reservations, and next reservation ID `1` are checked after reset. The state before the first reset and persistence across server restarts are separate coverage gaps.
- The uniqueness scenarios compare IDs for bookings created within the same scenario.
