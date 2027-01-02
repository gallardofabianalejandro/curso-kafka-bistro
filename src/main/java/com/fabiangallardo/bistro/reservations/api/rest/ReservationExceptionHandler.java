package com.fabiangallardo.bistro.reservations.api.rest;

import com.fabiangallardo.bistro.reservations.domain.exception.InvalidReservationException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationNotFoundException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeInPastException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeTooFarException;
import com.nacionservicios.emv.errorhandling.web.ApiV1;
import com.nacionservicios.emv.errorhandling.web.ProblemFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Solo las excepciones propias; la validación y los errores generales los resuelve el starter. */
@RestControllerAdvice(annotations = ApiV1.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ReservationExceptionHandler {

    private final ProblemFactory problems;

    public ReservationExceptionHandler(ProblemFactory problems) {
        this.problems = problems;
    }

    @ExceptionHandler(ReservationTimeInPastException.class)
    ResponseEntity<ProblemDetail> timeInPast(ReservationTimeInPastException e) {
        return unprocessable("RESERVATION_TIME_IN_PAST", e);
    }

    @ExceptionHandler(ReservationTimeTooFarException.class)
    ResponseEntity<ProblemDetail> timeTooFar(ReservationTimeTooFarException e) {
        return unprocessable("RESERVATION_TIME_TOO_FAR", e);
    }

    @ExceptionHandler(InvalidReservationException.class)
    ResponseEntity<ProblemDetail> invalidData(InvalidReservationException e) {
        return unprocessable("VALIDATION_ERROR", e);
    }

    @ExceptionHandler(ReservationNotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(ReservationNotFoundException e) {
        return problems.problem(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", String.valueOf(e.getMessage()));
    }

    private ResponseEntity<ProblemDetail> unprocessable(String errorCode, RuntimeException e) {
        return problems.problem(HttpStatus.UNPROCESSABLE_CONTENT, errorCode, String.valueOf(e.getMessage()));
    }
}
