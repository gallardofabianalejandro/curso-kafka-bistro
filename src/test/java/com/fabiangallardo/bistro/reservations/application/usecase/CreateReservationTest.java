package com.fabiangallardo.bistro.reservations.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeInPastException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeTooFarException;
import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import com.fabiangallardo.bistro.reservations.domain.model.ReservationStatus;
import com.fabiangallardo.bistro.reservations.domain.model.TableCandidate;
import com.fabiangallardo.bistro.reservations.domain.port.in.CreateReservationUseCase;
import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationRepository;
import com.fabiangallardo.bistro.reservations.domain.port.out.TableCatalog;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

class CreateReservationTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 15, 12, 0);

    /** Registro de todo lo que pasa, en orden. */
    private final List<String> events = new ArrayList<>();

    private final List<Reservation> saved = new ArrayList<>();
    private final Set<Long> taken = new HashSet<>();
    private final Set<String> usedCodes = new HashSet<>();
    private final ArrayDeque<String> codes = new ArrayDeque<>(List.of("AAAAAAAA", "BBBBBBBB"));
    private List<TableCandidate> candidates = List.of(new TableCandidate(1L, 4), new TableCandidate(2L, 6));
    private @Nullable RuntimeException catalogFailure;

    private final ReservationRepository repository = new ReservationRepository() {
        @Override
        public void save(Reservation reservation) {
            events.add("save " + reservation.status());
            saved.add(reservation);
        }

        @Override
        public java.util.Optional<Reservation> findByCode(String reservationCode) {
            return java.util.Optional.empty();
        }

        @Override
        public boolean existsByCode(String reservationCode) {
            return usedCodes.contains(reservationCode);
        }

        @Override
        public boolean hasConfirmedReservation(long tableId) {
            events.add("check " + tableId);
            return taken.contains(tableId);
        }
    };

    private final TableCatalog catalog = new TableCatalog() {
        @Override
        public List<TableCandidate> findCandidates(int partySize) {
            if (catalogFailure != null) {
                throw catalogFailure;
            }
            return candidates;
        }

        @Override
        public void lock(long tableId) {
            events.add("lock " + tableId);
        }
    };

    private final PlatformTransactionManager transactions = new PlatformTransactionManager() {
        @Override
        public TransactionStatus getTransaction(@Nullable TransactionDefinition definition) {
            events.add("begin");
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            events.add("commit");
        }

        @Override
        public void rollback(TransactionStatus status) {
            events.add("rollback");
        }
    };

    private Reservation create(LocalDateTime time) {
        Instant now = NOW.atZone(ZONE).toInstant();
        var service = new CreateReservationService(
                repository, catalog, codes::removeFirst, Clock.fixed(now, ZONE), transactions);
        return service.create(new CreateReservationUseCase.Command("Ana", "ana@example.com", time, 4));
    }

    @Test
    void create_whenATableIsFree_thenSavesPendingAndThenConfirmsWithTheLockHeld() {
        var reservation = create(NOW.plusDays(1));

        assertThat(reservation.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservation.assignedTableId()).isEqualTo(1L);
        assertThat(reservation.reservationCode()).isEqualTo("AAAAAAAA");
        assertThat(events)
                .containsExactly(
                        "begin", "save PENDING", "commit", "begin", "lock 1", "check 1", "save CONFIRMED", "commit");
    }

    @Test
    void create_whenTheFirstTableIsTaken_thenUsesTheNextOne() {
        taken.add(1L);

        assertThat(create(NOW.plusDays(1)).assignedTableId()).isEqualTo(2L);
    }

    @Test
    void create_whenEveryTableIsTaken_thenRejects() {
        taken.addAll(List.of(1L, 2L));

        assertThat(create(NOW.plusDays(1)).status()).isEqualTo(ReservationStatus.REJECTED);
    }

    @Test
    void create_whenThereAreNoCandidates_thenRejects() {
        candidates = List.of();

        assertThat(create(NOW.plusDays(1)).status()).isEqualTo(ReservationStatus.REJECTED);
    }

    @Test
    void create_whenTheDecisionFails_thenTheReservationStaysPending() {
        catalogFailure = new IllegalStateException("sin base");

        assertThatThrownBy(() -> create(NOW.plusDays(1))).isSameAs(catalogFailure);
        assertThat(saved).extracting(Reservation::status).containsExactly(ReservationStatus.PENDING);
        assertThat(events).endsWith("begin", "rollback");
    }

    @Test
    void create_whenTheCodeAlreadyExists_thenGeneratesAnotherOne() {
        usedCodes.add("AAAAAAAA");

        assertThat(create(NOW.plusDays(1)).reservationCode()).isEqualTo("BBBBBBBB");
    }

    @Test
    void create_whenTimeIsNotAfterNow_thenFailsWithoutSaving() {
        assertThatThrownBy(() -> create(NOW)).isInstanceOf(ReservationTimeInPastException.class);
        assertThatThrownBy(() -> create(NOW.minusMinutes(1))).isInstanceOf(ReservationTimeInPastException.class);
        assertThat(saved).isEmpty();
    }

    @Test
    void create_whenTimeIsMoreThanAYearAhead_thenFailsWithoutSaving() {
        assertThatThrownBy(() -> create(NOW.plusYears(1).plusMinutes(1)))
                .isInstanceOf(ReservationTimeTooFarException.class);
        assertThat(saved).isEmpty();
    }

    @Test
    void create_whenTimeIsExactlyAYearAhead_thenIsAccepted() {
        assertThat(create(NOW.plusYears(1)).status()).isEqualTo(ReservationStatus.CONFIRMED);
    }
}
