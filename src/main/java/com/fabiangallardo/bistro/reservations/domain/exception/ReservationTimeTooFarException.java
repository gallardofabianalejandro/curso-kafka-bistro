package com.fabiangallardo.bistro.reservations.domain.exception;

public class ReservationTimeTooFarException extends RuntimeException {

    public ReservationTimeTooFarException() {
        super("No se puede reservar con más de un año de anticipación");
    }
}
