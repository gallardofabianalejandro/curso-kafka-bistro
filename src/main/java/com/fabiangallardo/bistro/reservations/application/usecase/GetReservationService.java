package com.fabiangallardo.bistro.reservations.application.usecase;

import com.fabiangallardo.bistro.reservations.domain.exception.ReservationNotFoundException;
import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import com.fabiangallardo.bistro.reservations.domain.port.in.GetReservationUseCase;
import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationRepository;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class GetReservationService implements GetReservationUseCase {

    private final ReservationRepository reservations;

    public GetReservationService(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    @Override
    public Reservation get(String reservationCode) {
        var code = reservationCode.toUpperCase(Locale.ROOT);
        return reservations.findByCode(code).orElseThrow(() -> new ReservationNotFoundException(code));
    }
}
