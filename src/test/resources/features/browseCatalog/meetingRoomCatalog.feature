@rooms
Feature: Meeting room catalog

  Scenario: An employee can find all meeting rooms and their details
    Given the assessment data has been reset
    When the employee lists rooms
    Then the response status is 200
    And the room list contains exactly these rooms:
      | id | name    | capacity | location |
      | 1  | Atlas   | 4        | Floor 1  |
      | 2  | Orion   | 8        | Floor 2  |
      | 3  | Phoenix | 12       | Floor 3  |

  Scenario: An employee can look up a room by ID
    Given room 2 is in the catalog
    When the employee retrieves room 2
    Then the response status is 200
    And the room details are:
      | id | name  | capacity | location |
      | 2  | Orion | 8        | Floor 2  |

  Scenario: A lookup for a missing room returns a JSON error
    Given room 999 is absent from the catalog
    When the employee retrieves room 999
    Then the catalog response describes a 404 error

  Scenario Outline: An employee cannot <change> a room
    Given room 1 is in the catalog
    When the employee tries to change the room catalog using <method>
    Then the catalog change is rejected with a 405 error
    When the employee lists rooms
    Then the response status is 200
    And the room list contains exactly these rooms:
      | id | name    | capacity | location |
      | 1  | Atlas   | 4        | Floor 1  |
      | 2  | Orion   | 8        | Floor 2  |
      | 3  | Phoenix | 12       | Floor 3  |

    Examples:
      | change         | method |
      | add            | POST   |
      | replace        | PUT    |
      | partially edit | PATCH  |
      | remove         | DELETE |
