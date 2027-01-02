package com.fabiangallardo.bistro.reservations.infrastructure.persistence;

import com.fabiangallardo.bistro.reservations.domain.model.ReservationStatus;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReservationJpaRepository extends JpaRepository<ReservationEntity, UUID> {

    boolean existsByReservationCode(String reservationCode);

    boolean existsByAssignedTableIdAndStatus(long assignedTableId, ReservationStatus status);
}
