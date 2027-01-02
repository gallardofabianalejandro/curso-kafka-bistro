package com.fabiangallardo.bistro.reservations.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReservationTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2027, 3, 10, 21, 0);

    private static Reservation pending(String name, String email, LocalDateTime time, int partySize) {
        return Reservation.pending(UUID.randomUUID(), "K7M2QX9D", name, email, time, partySize);
    }

    private static Reservation valid() {
        return pending("Ana Pérez", "ana@example.com", TIME, 4);
    }

    @Test
    void pending_whenDataIsValid_thenHasNoTable() {
        var reservation = valid();

        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
        assertThat(reservation.assignedTableId()).isNull();
    }

    @Test
    void confirm_whenPending_thenAssignsTheTable() {
        var confirmed = valid().confirm(3L);

        assertThat(confirmed.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(confirmed.assignedTableId()).isEqualTo(3L);
    }

    @Test
    void reject_whenPending_thenHasNoTable() {
        var rejected = valid().reject();

        assertThat(rejected.status()).isEqualTo(ReservationStatus.REJECTED);
        assertThat(rejected.assignedTableId()).isNull();
    }

    @Test
    void transition_whenAlreadyDecided_thenFails() {
        var confirmed = valid().confirm(1L);
        var rejected = valid().reject();

        assertThatThrownBy(confirmed::reject).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> rejected.confirm(1L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void constructor_whenStatusAndTableDoNotMatch_thenFails() {
        var id = UUID.randomUUID();

        assertThatThrownBy(() ->
                        new Reservation(id, "K7M2QX9D", "Ana", "a@b.com", TIME, 2, ReservationStatus.CONFIRMED, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() ->
                        new Reservation(id, "K7M2QX9D", "Ana", "a@b.com", TIME, 2, ReservationStatus.REJECTED, 1L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void pending_whenNameOrEmailIsBlank_thenFails(String blank) {
        assertThatThrownBy(() -> pending(blank, "a@b.com", TIME, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pending("Ana", blank, TIME, 2)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pending_whenLimitsAreExceeded_thenFails() {
        assertThatThrownBy(() -> pending("a".repeat(101), "a@b.com", TIME, 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pending("Ana", "a".repeat(255), TIME, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pending("Ana", "a@b.com", TIME, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pending("Ana", "a@b.com", TIME.plusSeconds(30), 2))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pending_whenAtTheLimits_thenIsAccepted() {
        var reservation = pending("a".repeat(100), "a".repeat(254), TIME, 1);

        assertThat(reservation.customerName()).hasSize(100);
    }
}
