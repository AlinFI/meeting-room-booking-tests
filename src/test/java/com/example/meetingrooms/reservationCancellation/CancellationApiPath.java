package com.example.meetingrooms.reservationCancellation;

import com.example.meetingrooms.makeReservation.ReservationApiPath;

final class CancellationApiPath {
    static final String CANCELLATION = ReservationApiPath.RESERVATION + "/cancel";

    private CancellationApiPath() {
    }
}
