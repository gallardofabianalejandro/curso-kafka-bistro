package com.fabiangallardo.bistro.reservations.domain.exception;

public class ReservationTimeInPastException extends RuntimeException {

    public ReservationTimeInPastException() {
        super("La fecha y hora de la reserva deben ser posteriores a la actual");
    }
}
