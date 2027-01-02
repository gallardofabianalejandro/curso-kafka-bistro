package com.fabiangallardo.bistro.reservations.domain.exception;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(String reservationCode) {
        super("No existe una reserva con el código " + reservationCode);
    }
}
