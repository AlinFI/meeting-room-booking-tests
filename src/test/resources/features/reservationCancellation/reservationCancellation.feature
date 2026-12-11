@cancellation
Feature: Reservation cancellation
  Employees can cancel a booking to release the room and retain a record of the reservation.

  Scenario: A cancelled reservation remains visible
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    When the employee cancels the reservation
    Then the response status is 200
    And the response describes the remembered reservation as CANCELLED
    When the employee retrieves the reservation
    Then the response status is 200
    And the response describes the remembered reservation as CANCELLED
    When the employee lists reservations
    Then the response status is 200
    And the reservation list contains only the cancelled reservation

  Scenario: The released time can be booked again
    Given room 1 has a reservation from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    And the reservation has been cancelled
    When the employee requests a reservation for room 1 as "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    Then the response status is 201
    And the response describes an ACTIVE reservation for room 1 booked by "sam@example.com" from "2040-06-10T10:00:00Z" to "2040-06-10T11:00:00Z"
    And the new booking has a different ID from the cancelled reservation
    When the employee lists reservations
    Then the response status is 200
    And the reservation list contains the cancelled reservation and the new active booking

  Scenario: An employee cannot cancel a reservation that does not exist
    Given the reservation list is empty
    When the employee cancels reservation 9999
    Then the cancellation response describes a 404 error
