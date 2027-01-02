package com.fabiangallardo.bistro.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import com.fabiangallardo.bistro.TestcontainersConfig;
import com.fabiangallardo.bistro.reservations.domain.model.ReservationStatus;
import com.fabiangallardo.bistro.reservations.domain.port.in.CreateReservationUseCase;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class ReservationConcurrencyIntegrationTest {

    @Autowired
    private CreateReservationUseCase createReservation;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @RepeatedTest(20)
    void create_whenTwoRequestsRaceForTheLastTable_thenOnlyOneIsConfirmed() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("delete from reservations.reservation");
            jdbc.update("delete from tables.dining_table");
            jdbc.update("insert into tables.dining_table (table_number, capacity) values ('M1', 4)");
        });
        var time = LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"))
                .plusDays(30)
                .truncatedTo(ChronoUnit.MINUTES);
        var command = new CreateReservationUseCase.Command("Ana", "ana@example.com", time, 2);
        var start = new CyclicBarrier(2);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = CompletableFuture.supplyAsync(() -> race(start, command), executor);
            var second = CompletableFuture.supplyAsync(() -> race(start, command), executor);

            assertThat(java.util.List.of(first.join(), second.join()))
                    .containsExactlyInAnyOrder(ReservationStatus.CONFIRMED, ReservationStatus.REJECTED);
        }
    }

    private ReservationStatus race(CyclicBarrier start, CreateReservationUseCase.Command command) {
        try {
            start.await(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return createReservation.create(command).status();
    }
}
