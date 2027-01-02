package com.fabiangallardo.bistro.reservations.api.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.jspecify.annotations.Nullable;

public record CreateReservationRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
        @Nullable
        String customerName,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no es válido")
        @Size(max = 254, message = "El email admite hasta 254 caracteres")
        @Nullable
        String customerEmail,

        @JsonFormat(lenient = OptBoolean.FALSE) // sin esto se acepta una zona y se descarta en silencio
        @NotNull(message = "La fecha y hora son obligatorias")
        @Nullable
        LocalDateTime reservationTime,

        @NotNull(message = "La cantidad de comensales es obligatoria")
        @Min(value = 1, message = "Debe haber al menos un comensal")
        @Nullable
        Integer partySize) {}
