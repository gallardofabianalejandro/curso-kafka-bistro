package com.fabiangallardo.bistro.reservations.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fabiangallardo.bistro.reservations.domain.exception.ReservationNotFoundException;
import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetReservationTest {

    private final Reservation stored = Reservation.pending(
            UUID.randomUUID(), "K7M2QX9D", "Ana", "ana@example.com", LocalDateTime.of(2027, 3, 10, 21, 0), 2);

    private final ReservationRepository repository = new ReservationRepository() {
        @Override
        public void save(Reservation reservation) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsByCode(String reservationCode) {
            return false;
        }

        @Override
        public boolean hasConfirmedReservation(long tableId) {
            return false;
        }

        @Override
        public Optional<Reservation> findByCode(String reservationCode) {
            return Optional.of(stored).filter(r -> r.reservationCode().equals(reservationCode));
        }
    };

    private final GetReservationService service = new GetReservationService(repository);

    @Test
    void get_whenTheCodeExists_thenReturnsTheReservation() {
        assertThat(service.get("K7M2QX9D")).isEqualTo(stored);
    }

    @Test
    void get_whenTheCodeIsInLowerCase_thenFindsIt() {
        assertThat(service.get("k7m2qx9d")).isEqualTo(stored);
    }

    @Test
    void get_whenTheCodeDoesNotExist_thenFails() {
        assertThatThrownBy(() -> service.get("NOPE2222")).isInstanceOf(ReservationNotFoundException.class);
    }
}
