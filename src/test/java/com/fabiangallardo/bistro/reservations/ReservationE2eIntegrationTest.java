package com.fabiangallardo.bistro.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import com.fabiangallardo.bistro.TestcontainersConfig;
import com.fabiangallardo.bistro.reservations.api.response.ReservationResponse;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** De punta a punta: servidor en un puerto real, HTTP y PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class ReservationE2eIntegrationTest {

    @Autowired
    private RestTestClient http;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void reservation_whenRequestedAndThenQueried_thenKeepsItsStatus() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("delete from reservations.reservation");
            jdbc.update("delete from tables.dining_table");
            jdbc.update("insert into tables.dining_table (table_number, capacity) values ('M1', 4)");
        });
        var time = LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"))
                .plusDays(30)
                .truncatedTo(ChronoUnit.MINUTES);

        var created = Objects.requireNonNull(http.post()
                .uri("/api/v1/reservations")
                .body(Map.of(
                        "customerName",
                        "Ana",
                        "customerEmail",
                        "ana@example.com",
                        "reservationTime",
                        time.toString() + ":00",
                        "partySize",
                        2))
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody(ReservationResponse.class)
                .returnResult()
                .getResponseBody());

        assertThat(created.status()).isEqualTo("CONFIRMED");
        http.get()
                .uri("/api/v1/reservations/{code}", created.reservationCode())
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(ReservationResponse.class)
                .isEqualTo(created);
    }
}
