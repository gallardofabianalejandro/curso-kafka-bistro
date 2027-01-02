package com.fabiangallardo.bistro.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import com.fabiangallardo.bistro.TestcontainersConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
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
class ReservationQueryIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void setUp() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("delete from reservations.reservation");
            jdbc.update("""
                    insert into reservations.reservation
                        (id, reservation_code, customer_name, customer_email, reservation_time, party_size, status)
                    values (gen_random_uuid(), 'K7M2QX9D', 'Ana', 'ana@example.com', '2027-03-10 21:00', 2, 'REJECTED')
                    """);
        });
    }

    @Test
    void get_whenTheCodeExists_thenReturnsOnlyCodeAndStatus() {
        var result = get("K7M2QX9D");

        assertThat(result)
                .hasStatus(200)
                .bodyJson()
                .isStrictlyEqualTo("{\"reservationCode\":\"K7M2QX9D\",\"status\":\"REJECTED\"}");
    }

    @Test
    void get_whenTheCodeIsInLowerCase_thenFindsIt() {
        assertThat(get("k7m2qx9d")).hasStatus(200);
    }

    @Test
    void get_whenTheCodeDoesNotExist_thenReturns404() {
        assertThat(get("NOPE2222"))
                .hasStatus(404)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("RESERVATION_NOT_FOUND");
    }

    private MvcTestResult get(String code) {
        return mvc.get().uri("/api/v1/reservations/{code}", code).exchange();
    }
}
