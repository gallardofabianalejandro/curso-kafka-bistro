package com.fabiangallardo.bistro.reservations.infrastructure.persistence;

import com.fabiangallardo.bistro.reservations.domain.model.ReservationStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReservationJpaRepository extends JpaRepository<ReservationEntity, UUID> {

    Optional<ReservationEntity> findByReservationCode(String reservationCode);

    boolean existsByReservationCode(String reservationCode);

    boolean existsByAssignedTableIdAndStatus(long assignedTableId, ReservationStatus status);
}
