@availability
Feature: Meeting room availability

  Scenario: Checking a free room does not create a reservation
    Given the reservation list is empty
    When the employee checks availability for room 1 from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the response status is 200
    And room 1 is shown as available for that interval
    When the employee lists reservations
    Then the response status is 200
    And the availability check did not create a reservation

  Scenario Outline: An employee checks <case> while Atlas is booked
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee checks availability for room <room> from "<start>" to "<end>"
    Then the response status is 200
    And the availability response shows room <room> is <result>

    Examples:
      | case                              | room | start                     | end                       | result      |
      | a partially overlapping interval  | 1    | 2040-06-10T10:45:00Z      | 2040-06-10T11:15:00Z      | unavailable |
      | the same instants with an offset  | 1    | 2040-06-10T13:00:00+03:00 | 2040-06-10T14:00:00+03:00 | unavailable |
      | an interval ending at the booking | 1    | 2040-06-10T09:00:00Z      | 2040-06-10T10:00:00Z      | available   |
      | an interval starting at its end   | 1    | 2040-06-10T11:00:00Z      | 2040-06-10T12:00:00Z      | available   |
      | another room at the same time     | 2    | 2040-06-10T10:00:00Z      | 2040-06-10T11:00:00Z      | available   |

  Scenario: A cancelled reservation does not affect room availability
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    And the reservation has been cancelled
    When the employee checks availability for room 1 from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the response status is 200
    And the availability response shows room 1 is available

  Scenario Outline: An availability check accepts the <boundary> booking duration
    Given room 1 is in the catalog
    When the employee checks availability for room 1 from "2040-06-10T10:00:00Z" to "<end>"
    Then the response status is 200
    And the availability response shows room 1 is available

    Examples:
      | boundary | end                  |
      | minimum  | 2040-06-10T10:15:00Z |
      | maximum  | 2040-06-10T14:00:00Z |

  Scenario Outline: An availability check rejects <case>
    Given room 1 is in the catalog
    When the employee checks availability for room 1 from "<start>" to "<end>"
    Then the availability response describes a 400 error

    Examples:
      | case                           | start                | end                  |
      | an interval below 15 minutes   | 2040-06-10T10:00:00Z | 2040-06-10T10:14:59Z |
      | an interval above four hours   | 2040-06-10T10:00:00Z | 2040-06-10T14:00:01Z |
      | equal start and end times      | 2040-06-10T10:00:00Z | 2040-06-10T10:00:00Z |
      | an end time before the start   | 2040-06-10T10:00:00Z | 2040-06-10T09:00:00Z |
      | a start time without an offset | 2040-06-10T10:00:00  | 2040-06-10T11:00:00Z |
      | an end time without an offset  | 2040-06-10T10:00:00Z | 2040-06-10T11:00:00  |
      | a malformed end time           | 2040-06-10T10:00:00Z | not-a-timestamp      |

  Scenario: Checking availability for a missing room returns a JSON error
    Given room 999 is absent from the catalog
    When the employee checks availability for room 999 from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the availability response describes a 404 error

  Scenario Outline: An availability check requires <parameter>
    Given room 1 is in the catalog
    When the employee checks availability without <parameter>
    Then the availability response describes a 400 error

    Examples:
      | parameter |
      | startTime |
      | endTime   |
