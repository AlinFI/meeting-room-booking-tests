package com.example.meetingrooms.reservationCancellation;

import com.example.meetingrooms.makeReservation.ReservationResponseDetails;

final class CancellationDetails {
    private CancellationDetails() {
    }

    static ReservationResponseDetails expectedReservation(ReservationResponseDetails original) {
        return original.withStatus("CANCELLED");
    }
}
