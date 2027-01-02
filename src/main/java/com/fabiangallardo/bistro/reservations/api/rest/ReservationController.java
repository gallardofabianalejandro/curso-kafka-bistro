package com.fabiangallardo.bistro.reservations.api.rest;

import com.fabiangallardo.bistro.reservations.api.request.CreateReservationRequest;
import com.fabiangallardo.bistro.reservations.api.response.ReservationResponse;
import com.fabiangallardo.bistro.reservations.domain.port.in.CreateReservationUseCase;
import com.nacionservicios.emv.errorhandling.web.ApiV1;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@ApiV1
@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final CreateReservationUseCase createReservation;

    public ReservationController(CreateReservationUseCase createReservation) {
        this.createReservation = createReservation;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody CreateReservationRequest request) {
        // @Valid ya garantizó que ningún campo es nulo.
        var reservation = createReservation.create(new CreateReservationUseCase.Command(
                Objects.requireNonNull(request.customerName()),
                Objects.requireNonNull(request.customerEmail()),
                Objects.requireNonNull(request.reservationTime()),
                Objects.requireNonNull(request.partySize())));
        return ResponseEntity.created(URI.create("/api/v1/reservations/" + reservation.reservationCode()))
                .body(new ReservationResponse(
                        reservation.reservationCode(), reservation.status().name()));
    }
}
