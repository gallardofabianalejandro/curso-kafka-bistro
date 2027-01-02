package com.fabiangallardo.bistro.reservations.infrastructure.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ReservationConfig {

    /** Un solo restaurante, en Argentina: "ahora" no depende de la zona del servidor. */
    @Bean
    public Clock reservationClock() {
        return Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));
    }
}
