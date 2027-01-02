package com.fabiangallardo.bistro.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import com.fabiangallardo.bistro.TestcontainersConfig;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class ReservationCreationIntegrationTest {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final LocalDateTime future = LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"))
            .plusDays(30)
            .truncatedTo(ChronoUnit.MINUTES);

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transaction;

    @BeforeEach
    void setUp() {
        transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> {
            jdbc.update("delete from reservations.reservation");
            jdbc.update("delete from tables.dining_table");
        });
    }

    @Test
    void create_whenTheOnlyTableGetsTaken_thenLaterRequestsAreRejectedAtAnyTime() {
        var tableId = insertTable("M1", 4);

        assertThat(request(future, 4))
                .hasStatus(201)
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("CONFIRMED");
        assertThat(request(future, 4))
                .hasStatus(201)
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("REJECTED");
        assertThat(request(future.plusDays(1), 4))
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("REJECTED");
        assertThat(rows())
                .extracting(row -> row.get("status"), row -> row.get("assigned_table_id"))
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("CONFIRMED", tableId),
                        org.assertj.core.groups.Tuple.tuple("REJECTED", null),
                        org.assertj.core.groups.Tuple.tuple("REJECTED", null));
    }

    @Test
    void create_whenTheGroupDoesNotFit_thenIsRejected() {
        insertTable("M1", 4);

        assertThat(request(future, 20))
                .hasStatus(201)
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("REJECTED");
    }

    @Test
    void create_whenThereAreNoTables_thenIsRejected() {
        assertThat(request(future, 2))
                .hasStatus(201)
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("REJECTED");
    }

    @Test
    void create_whenStored_thenKeepsTheRequestedTimeWithoutShift() {
        request(future, 2);

        var stored = transaction.execute(status -> jdbc.queryForObject(
                "select to_char(reservation_time, 'YYYY-MM-DD\"T\"HH24:MI:SS') from reservations.reservation",
                String.class));

        assertThat(stored).isEqualTo(FORMAT.format(future));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "Ana | a@b.com | 2020-01-01T10:00:00 | 2 | 422",
                "Ana | a@b.com | +20000-01-01T10:00:00 | 2 | 422",
                "Ana | a@b.com | 2999-01-01T10:00:00 | 2 | 422",
                "Ana | a@b.com | 2027-03-10T21:00:30 | 2 | 422",
                "Ana | a@b.com | 2027-03-10T21:00:00Z | 2 | 400",
                "Ana | a@b.com | 2027-03-10T21:00:00 | 0 | 422",
                "Ana | sin-arroba | 2027-03-10T21:00:00 | 2 | 422"
            })
    void create_whenDataIsInvalid_thenFailsWithoutARow(
            String name, String email, String time, int partySize, int status) {
        assertThat(post(name, email, time, partySize)).hasStatus(status);
        assertThat(rows()).isEmpty();
    }

    @Test
    void create_whenTextsAreTooLong_thenFailsWithoutARow() {
        assertThat(post("a".repeat(101), "a@b.com", FORMAT.format(future), 2)).hasStatus(422);
        assertThat(post("Ana", "a".repeat(250) + "@b.com", FORMAT.format(future), 2))
                .hasStatus(422);
        assertThat(rows()).isEmpty();
    }

    @Test
    void create_whenTheDecisionFails_thenLeavesAPendingRowWithoutTable(CapturedOutput output) {
        var tableId = insertTable("M1", 4);

        transaction.executeWithoutResult(status -> {
            jdbc.queryForList("select id from tables.dining_table where id = ? for update", tableId);

            var result = java.util.concurrent.CompletableFuture.supplyAsync(() -> request(future, 2))
                    .join();

            assertThat(result).hasStatus(500).bodyJson().doesNotHavePath("$.reservationCode");
        });

        assertThat(rows()).singleElement().satisfies(row -> {
            assertThat(row.get("status")).isEqualTo("PENDING");
            assertThat(row.get("assigned_table_id")).isNull();
        });
        assertThat(output).doesNotContain("Nombre Privado", "privado@example.com");
    }

    @Test
    void create_whenLogging_thenNeverWritesNameOrEmail(CapturedOutput output) {
        insertTable("M1", 4);

        request(future, 2);
        post("Nombre Privado", "privado@example.com", "2020-01-01T10:00:00", 2);

        assertThat(output).doesNotContain("Nombre Privado", "privado@example.com");
    }

    private MvcTestResult request(LocalDateTime time, int partySize) {
        return post("Nombre Privado", "privado@example.com", FORMAT.format(time), partySize);
    }

    private MvcTestResult post(String name, String email, String time, int partySize) {
        var json = """
                {"customerName": "%s", "customerEmail": "%s", "reservationTime": "%s", "partySize": %d}
                """.formatted(name, email, time, partySize);
        return mvc.post()
                .uri("/api/v1/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private List<Map<String, Object>> rows() {
        return Objects.requireNonNull(
                transaction.execute(status -> jdbc.queryForList("select * from reservations.reservation")));
    }

    private long insertTable(String tableNumber, int capacity) {
        return Objects.requireNonNull(transaction.execute(status -> jdbc.queryForObject(
                "insert into tables.dining_table (table_number, capacity) values (?, ?) returning id",
                Long.class,
                tableNumber,
                capacity)));
    }
}
