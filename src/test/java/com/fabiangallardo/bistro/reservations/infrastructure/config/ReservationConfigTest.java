package com.fabiangallardo.bistro.reservations.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ReservationConfigTest {

    @Test
    void reservationClock_whenCreated_thenUsesArgentinaZone() {
        var clock = new ReservationConfig().reservationClock();

        assertThat(clock.getZone()).isEqualTo(ZoneId.of("America/Argentina/Buenos_Aires"));
    }
}
