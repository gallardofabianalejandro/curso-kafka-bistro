package com.fabiangallardo.bistro.reservations.infrastructure.persistence;

import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import com.fabiangallardo.bistro.reservations.domain.model.ReservationStatus;
import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JpaReservationRepositoryAdapter implements ReservationRepository {

    private final ReservationJpaRepository repository;
    private final ReservationMapper mapper;

    JpaReservationRepositoryAdapter(ReservationJpaRepository repository, ReservationMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void save(Reservation reservation) {
        repository.save(mapper.toEntity(reservation));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Reservation> findByCode(String reservationCode) {
        return repository.findByReservationCode(reservationCode).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCode(String reservationCode) {
        return repository.existsByReservationCode(reservationCode);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasConfirmedReservation(long tableId) {
        return repository.existsByAssignedTableIdAndStatus(tableId, ReservationStatus.CONFIRMED);
    }
}
