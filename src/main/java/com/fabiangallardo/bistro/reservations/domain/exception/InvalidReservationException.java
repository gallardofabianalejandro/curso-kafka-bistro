package com.fabiangallardo.bistro.reservations.domain.exception;

/** Un dato de la reserva no cumple las reglas del dominio. */
public class InvalidReservationException extends IllegalArgumentException {

    public InvalidReservationException(String message) {
        super(message);
    }
}
