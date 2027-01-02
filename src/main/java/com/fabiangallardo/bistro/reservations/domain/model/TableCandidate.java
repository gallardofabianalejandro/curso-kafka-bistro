package com.fabiangallardo.bistro.reservations.domain.model;

/** Lo único que las reservas necesitan saber de una mesa. */
public record TableCandidate(long id, int capacity) {}
