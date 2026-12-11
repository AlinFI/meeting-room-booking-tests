package com.example.meetingrooms.makeReservation;

/** Shares booking details between steps within a single Cucumber scenario. */
public final class ReservationScenarioState {
    private ReservationResponseDetails remembered;
    private ReservationResponseDetails latestBooking;

    public ReservationResponseDetails remembered() {
        return remembered;
    }

    void remember(ReservationResponseDetails reservation) {
        remembered = reservation;
    }

    public ReservationResponseDetails latestBooking() {
        return latestBooking;
    }

    void recordBooking(ReservationResponseDetails reservation) {
        latestBooking = reservation;
    }
}
