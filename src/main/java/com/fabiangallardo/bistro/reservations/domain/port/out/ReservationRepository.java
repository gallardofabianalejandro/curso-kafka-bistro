package com.fabiangallardo.bistro.reservations.domain.port.out;

import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import java.util.Optional;

public interface ReservationRepository {

    void save(Reservation reservation);

    Optional<Reservation> findByCode(String reservationCode);

    boolean existsByCode(String reservationCode);

    boolean hasConfirmedReservation(long tableId);
}
