package com.fabiangallardo.bistro.tables.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface DiningTableJpaRepository extends JpaRepository<DiningTableEntity, Long> {

    List<DiningTableEntity> findByCapacityGreaterThanEqual(int capacity);

    /** Vale solo para la transacción en curso. */
    @Query(value = "select set_config('lock_timeout', '5s', true)", nativeQuery = true)
    String limitLockWait();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from DiningTableEntity t where t.id = :id")
    Optional<DiningTableEntity> findByIdForUpdate(long id);
}
