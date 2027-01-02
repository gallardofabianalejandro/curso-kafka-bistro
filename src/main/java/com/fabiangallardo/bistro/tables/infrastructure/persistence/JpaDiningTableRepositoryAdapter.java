package com.fabiangallardo.bistro.tables.infrastructure.persistence;

import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import com.fabiangallardo.bistro.tables.domain.port.out.DiningTableRepository;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JpaDiningTableRepositoryAdapter implements DiningTableRepository {

    private final DiningTableJpaRepository repository;
    private final DiningTableMapper mapper;

    JpaDiningTableRepositoryAdapter(DiningTableJpaRepository repository, DiningTableMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiningTable> findByMinimumCapacity(int capacity) {
        return repository.findByCapacityGreaterThanEqual(capacity).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void lock(long tableId) {
        repository.limitLockWait();
        repository
                .findByIdForUpdate(tableId)
                .orElseThrow(() -> new IllegalStateException("No existe la mesa " + tableId));
    }
}
