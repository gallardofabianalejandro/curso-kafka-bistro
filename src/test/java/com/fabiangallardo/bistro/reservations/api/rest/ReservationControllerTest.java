package com.fabiangallardo.bistro.reservations.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fabiangallardo.bistro.reservations.domain.exception.InvalidReservationException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeInPastException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeTooFarException;
import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import com.fabiangallardo.bistro.reservations.domain.port.in.CreateReservationUseCase;
import com.nacionservicios.emv.errorhandling.autoconfigure.ErrorHandlingAutoConfiguration;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(ReservationController.class)
@ImportAutoConfiguration(ErrorHandlingAutoConfiguration.class)
@ActiveProfiles("test")
class ReservationControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private com.fabiangallardo.bistro.reservations.domain.port.in.GetReservationUseCase getReservation;

    @MockitoBean
    private CreateReservationUseCase createReservation;

    private static String body(String name, String email, String time, String partySize) {
        return """
                {"customerName": %s, "customerEmail": %s, "reservationTime": %s, "partySize": %s}
                """.formatted(name, email, time, partySize);
    }

    private static String validBody() {
        return body("\"Ana Pérez\"", "\"ana@example.com\"", "\"2027-03-10T21:00:00\"", "4");
    }

    private MvcTestResult post(String json) {
        return mvc.post()
                .uri("/api/v1/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    @Test
    void create_whenValid_thenReturns201WithLocationAndOnlyCodeAndStatus() {
        var decided = Reservation.pending(
                        UUID.randomUUID(),
                        "K7M2QX9D",
                        "Ana Pérez",
                        "ana@example.com",
                        LocalDateTime.of(2027, 3, 10, 21, 0),
                        4)
                .confirm(9L);
        when(createReservation.create(any())).thenReturn(decided);

        var result = post(validBody());

        assertThat(result).hasStatus(201).hasHeader("Location", "/api/v1/reservations/K7M2QX9D");
        assertThat(result).bodyJson().isStrictlyEqualTo("{\"reservationCode\":\"K7M2QX9D\",\"status\":\"CONFIRMED\"}");
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "null | \"a@b.com\" | \"2027-03-10T21:00:00\" | 4 | customerName | El nombre es obligatorio",
                "\"Ana\" | \"sin-arroba\" | \"2027-03-10T21:00:00\" | 4 | customerEmail | El email no es válido",
                "\"Ana\" | \"a@b.com\" | null | 4 | reservationTime | La fecha y hora son obligatorias",
                "\"Ana\" | \"a@b.com\" | \"2027-03-10T21:00:00\" | null | partySize | La cantidad de comensales es obligatoria",
                "\"Ana\" | \"a@b.com\" | \"2027-03-10T21:00:00\" | 0 | partySize | Debe haber al menos un comensal"
            })
    void create_whenAFieldIsInvalid_thenReturns422InSpanish(
            String name, String email, String time, String partySize, String field, String message) {
        var result = post(body(name, email, time, partySize));

        assertThat(result)
                .hasStatus(422)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("VALIDATION_ERROR");
        assertThat(result).bodyJson().extractingPath("$.fieldErrors." + field).isEqualTo(message);
        verifyNoInteractions(createReservation);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{",
                "{\"reservationTime\": \"mañana\"}",
                "{\"reservationTime\": \"2027-03-10T21:00:00Z\"}",
                "{\"reservationTime\": \"2027-03-10T21:00:00-03:00\"}",
                "{\"partySize\": 4.5}"
            })
    void create_whenBodyCannotBeRead_thenReturns400(String json) {
        var result = post(json);

        assertThat(result)
                .hasStatus(400)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("BAD_REQUEST");
        verifyNoInteractions(createReservation);
    }

    @Test
    void create_whenTimeIsPast_thenReturns422WithItsCode() {
        when(createReservation.create(any())).thenThrow(new ReservationTimeInPastException());

        var result = post(validBody());

        assertThat(result)
                .hasStatus(422)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("RESERVATION_TIME_IN_PAST");
    }

    @Test
    void create_whenTimeIsTooFar_thenReturns422WithItsCode() {
        when(createReservation.create(any())).thenThrow(new ReservationTimeTooFarException());

        var result = post(validBody());

        assertThat(result)
                .hasStatus(422)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("RESERVATION_TIME_TOO_FAR");
    }

    @Test
    void create_whenTheDomainRejectsTheData_thenReturns422() {
        when(createReservation.create(any()))
                .thenThrow(new InvalidReservationException("La hora admite hasta minutos"));

        var result = post(validBody());

        assertThat(result)
                .hasStatus(422)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("VALIDATION_ERROR");
    }

    @Test
    void create_whenTheDecisionFails_thenReturns500WithoutReservationCode() {
        when(createReservation.create(any())).thenThrow(new IllegalStateException("sin base"));

        var result = post(validBody());

        assertThat(result)
                .hasStatus(500)
                .bodyJson()
                .extractingPath("$.errorCode")
                .isEqualTo("INTERNAL_SERVER_ERROR");
        assertThat(result).bodyJson().doesNotHavePath("$.reservationCode");
    }
}
