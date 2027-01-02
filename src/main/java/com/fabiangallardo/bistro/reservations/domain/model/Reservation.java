package com.fabiangallardo.bistro.reservations.domain.model;

import com.fabiangallardo.bistro.reservations.domain.exception.InvalidReservationException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Reserva. Nace pendiente y se decide una sola vez. */
public record Reservation(
        UUID id,
        String reservationCode,
        String customerName,
        String customerEmail,
        LocalDateTime reservationTime,
        int partySize,
        ReservationStatus status,
        @Nullable Long assignedTableId) {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 254;

    public Reservation {
        require(!customerName.isBlank() && customerName.length() <= MAX_NAME_LENGTH, "El nombre no es válido");
        require(!customerEmail.isBlank() && customerEmail.length() <= MAX_EMAIL_LENGTH, "El email no es válido");
        require(
                reservationTime.equals(reservationTime.truncatedTo(ChronoUnit.MINUTES)),
                "La fecha y hora admiten precisión de minutos, sin segundos");
        require(partySize >= 1, "Debe haber al menos un comensal");
        require(
                (status == ReservationStatus.CONFIRMED) == (assignedTableId != null),
                "Solo una reserva confirmada tiene mesa asignada");
    }

    public static Reservation pending(
            UUID id,
            String reservationCode,
            String customerName,
            String customerEmail,
            LocalDateTime reservationTime,
            int partySize) {
        return new Reservation(
                id,
                reservationCode,
                customerName,
                customerEmail,
                reservationTime,
                partySize,
                ReservationStatus.PENDING,
                null);
    }

    public Reservation confirm(long tableId) {
        return decide(ReservationStatus.CONFIRMED, tableId);
    }

    public Reservation reject() {
        return decide(ReservationStatus.REJECTED, null);
    }

    private Reservation decide(ReservationStatus decision, @Nullable Long tableId) {
        if (status != ReservationStatus.PENDING) {
            throw new IllegalStateException("La reserva " + reservationCode + " ya fue decidida");
        }
        return new Reservation(
                id, reservationCode, customerName, customerEmail, reservationTime, partySize, decision, tableId);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new InvalidReservationException(message);
        }
    }

    /** Sin nombre ni email, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "Reservation[code=" + reservationCode + ", status=" + status + "]";
    }
}
