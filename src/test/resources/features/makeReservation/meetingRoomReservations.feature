@reservations
Feature: Meeting room reservations
  Employees can reserve meeting rooms for a defined interval without double bookings.

  Scenario: An employee can book a room and receives the reservation in UTC
    Given room 1 is in the catalog
    When the employee requests a reservation for room 1 as "sam@example.com" from "2040-06-10T12:00:00+02:00" to "2040-06-10T14:30:00+03:30"
    Then the response status is 201
    And the booking response describes an ACTIVE reservation for room 1 booked by "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"

  Scenario: An employee can retrieve a reservation by its assigned ID
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee retrieves the reservation
    Then the response status is 200
    And the lookup returns the remembered reservation as ACTIVE

  Scenario: An employee can list active reservations
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee lists reservations
    Then the response status is 200
    And the reservation list contains only the remembered reservation with status ACTIVE

  Scenario: An employee can list reservations when none exist
    Given the assessment data has been reset
    When the employee lists reservations
    Then the response status is 200
    And the reservation list contains no bookings

  Scenario Outline: An employee can book for <duration>
    Given room 1 is in the catalog
    When the employee requests a reservation for room 1 as "sam@example.com" from "2040-06-10T10:00:00Z" to "<end>"
    Then the response status is 201
    And the booking response describes an ACTIVE reservation for room 1 booked by "sam@example.com" from "2040-06-10T10:00:00Z" to "<end>"

    Examples:
      | duration              | end                  |
      | the 15-minute minimum | 2040-06-10T10:15:00Z |
      | the four-hour maximum | 2040-06-10T14:00:00Z |

  Scenario Outline: A booking rejects <invalid interval>
    Given room 1 is in the catalog
    When the employee requests a reservation for room 1 as "sam@example.com" from "<start>" to "<end>"
    Then the reservation response describes a 400 error

    Examples:
      | invalid interval                  | start                | end                  |
      | a duration below the minimum      | 2040-06-10T10:00:00Z | 2040-06-10T10:14:59Z |
      | a duration above the maximum      | 2040-06-10T10:00:00Z | 2040-06-10T14:00:01Z |
      | equal start and end times         | 2040-06-10T10:00:00Z | 2040-06-10T10:00:00Z |
      | an end time before the start time | 2040-06-10T11:00:00Z | 2040-06-10T10:00:00Z |
      | a start time without an offset    | 2040-06-10T10:00:00  | 2040-06-10T11:00:00Z |
      | an end time without an offset     | 2040-06-10T10:00:00Z | 2040-06-10T11:00:00  |

  Scenario Outline: A booking rejects <invalid email>
    Given room 1 is in the catalog
    When the employee requests a reservation for room 1 as "<email>" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the reservation response describes a 400 error

    Examples:
      | invalid email           | email |
      | an email with no domain | sam   |
      | a blank email           |       |

  Scenario Outline: A booking requires <field>
    Given room 1 is in the catalog
    When the employee requests a reservation without "<field>"
    Then the reservation response describes a 400 error

    Examples:
      | field         |
      | roomId        |
      | employeeEmail |
      | startTime     |
      | endTime       |

  Scenario: A booking for a missing room is rejected
    Given room 9999 is absent from the catalog
    When the employee requests a reservation for room 9999 as "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the reservation response describes a 404 error

  Scenario: An employee cannot retrieve a reservation that does not exist
    Given the reservation list is empty
    When the employee retrieves reservation 9999
    Then the reservation response describes a 404 error

  Scenario Outline: An existing reservation blocks <overlap> for the same room
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee requests a reservation for room 1 as "sam@example.com" from "<start>" to "<end>"
    Then the reservation request is rejected with a 409 conflict
    When the employee lists reservations
    Then the response status is 200
    And the reservation list contains only the remembered reservation with status ACTIVE

    Examples:
      | overlap                              | start                     | end                       |
      | a request that starts before it      | 2040-06-10T09:30:00Z      | 2040-06-10T10:30:00Z      |
      | a request that ends after it         | 2040-06-10T10:30:00Z      | 2040-06-10T11:30:00Z      |
      | a request fully within it            | 2040-06-10T10:15:00Z      | 2040-06-10T10:45:00Z      |
      | a request fully containing it        | 2040-06-10T09:30:00Z      | 2040-06-10T11:30:00Z      |
      | the same instants with other offsets | 2040-06-10T12:00:00+02:00 | 2040-06-10T06:00:00-05:00 |

  Scenario Outline: Adjacent bookings are allowed in the same room
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee requests a reservation for room 1 as "sam@example.com" from "<start>" to "<end>"
    Then the response status is 201
    And the response describes an ACTIVE reservation for room 1 booked by "sam@example.com" from "<start>" to "<end>"
    And the response has a different reservation ID

    Examples:
      | start                | end                  |
      | 2040-06-10T09:00:00Z | 2040-06-10T10:00:00Z |
      | 2040-06-10T11:00:00Z | 2040-06-10T12:00:00Z |

  Scenario: Different rooms can be reserved for the same time
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee requests a reservation for room 2 as "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the response status is 201
    And the response describes an ACTIVE reservation for room 2 booked by "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    And the response has a different reservation ID

  @concurrency
  Scenario: Concurrent requests for the same room and time allow only one booking
    Given the reservation list is empty
    When two employees request room 1 concurrently from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then one booking succeeds and one is rejected as a conflict
    When the employee lists reservations
    Then the response status is 200
    And the reservation list contains only the successful booking

  @reset
  Scenario: Resetting assessment data clears reservations and resets the next ID
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the assessment data is reset
    Then the response status is 200
    When the employee lists reservations
    Then the response status is 200
    And there are no reservations
    When the employee requests a reservation for room 1 as "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the response status is 201
    And the response has reservation ID 1
