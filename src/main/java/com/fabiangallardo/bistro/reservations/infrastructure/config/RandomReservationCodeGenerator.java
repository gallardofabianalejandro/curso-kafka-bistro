package com.fabiangallardo.bistro.reservations.infrastructure.config;

import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationCodeGenerator;
import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Códigos al azar: la consulta es pública, así que no deben poder adivinarse. */
@Component
class RandomReservationCodeGenerator implements ReservationCodeGenerator {

    /** Sin 0/O, 1/I ni L, que se confunden al dictarlos. */
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    private static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String next() {
        var code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
