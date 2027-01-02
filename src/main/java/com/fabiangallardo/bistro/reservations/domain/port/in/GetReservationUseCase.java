package com.fabiangallardo.bistro.reservations.domain.port.in;

import com.fabiangallardo.bistro.reservations.domain.model.Reservation;

public interface GetReservationUseCase {

    /** No distingue mayúsculas de minúsculas. */
    Reservation get(String reservationCode);
}
