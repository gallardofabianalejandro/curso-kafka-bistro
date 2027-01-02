package com.fabiangallardo.bistro.tables.application.usecase;

import com.fabiangallardo.bistro.tables.domain.port.in.LockTableUseCase;
import com.fabiangallardo.bistro.tables.domain.port.out.DiningTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LockTableService implements LockTableUseCase {

    private final DiningTableRepository repository;

    public LockTableService(DiningTableRepository repository) {
        this.repository = repository;
    }

    /** Sin una transacción abierta el bloqueo se liberaría en el acto, por eso se exige. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(long tableId) {
        repository.lock(tableId);
    }
}
