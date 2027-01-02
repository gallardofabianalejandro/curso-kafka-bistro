package com.fabiangallardo.bistro.reservations.domain.port.out;

import com.fabiangallardo.bistro.reservations.domain.model.Reservation;

public interface ReservationRepository {

    void save(Reservation reservation);

    boolean existsByCode(String reservationCode);

    boolean hasConfirmedReservation(long tableId);
}
