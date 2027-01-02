package com.fabiangallardo.bistro.reservations.domain.port.in;

import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import java.time.LocalDateTime;

public interface CreateReservationUseCase {

    /** Registra el pedido y lo decide en el momento. */
    Reservation create(Command command);

    record Command(String customerName, String customerEmail, LocalDateTime reservationTime, int partySize) {}
}
