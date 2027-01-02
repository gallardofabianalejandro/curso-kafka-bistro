package com.fabiangallardo.bistro.reservations.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RandomReservationCodeGeneratorTest {

    @Test
    void next_whenCalledManyTimes_thenReturnsDistinctCodesWithoutConfusingCharacters() {
        var generator = new RandomReservationCodeGenerator();

        var codes = Stream.generate(generator::next).limit(500).toList();

        assertThat(codes).doesNotHaveDuplicates().allMatch(code -> code.matches("[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{8}"));
    }
}
