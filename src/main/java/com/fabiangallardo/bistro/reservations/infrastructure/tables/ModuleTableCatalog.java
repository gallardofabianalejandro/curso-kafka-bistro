package com.fabiangallardo.bistro.reservations.infrastructure.tables;

import com.fabiangallardo.bistro.reservations.domain.model.TableCandidate;
import com.fabiangallardo.bistro.reservations.domain.port.out.TableCatalog;
import com.fabiangallardo.bistro.tables.domain.port.in.FindCandidateTablesUseCase;
import com.fabiangallardo.bistro.tables.domain.port.in.LockTableUseCase;
import java.util.List;
import org.springframework.stereotype.Component;

/** Traduce los puertos de entrada del módulo de mesas al modelo de las reservas. */
@Component
class ModuleTableCatalog implements TableCatalog {

    private final FindCandidateTablesUseCase findCandidates;
    private final LockTableUseCase lockTable;

    ModuleTableCatalog(FindCandidateTablesUseCase findCandidates, LockTableUseCase lockTable) {
        this.findCandidates = findCandidates;
        this.lockTable = lockTable;
    }

    @Override
    public List<TableCandidate> findCandidates(int partySize) {
        return findCandidates.findCandidates(partySize).stream()
                .map(table -> new TableCandidate(table.id(), table.capacity()))
                .toList();
    }

    @Override
    public void lock(long tableId) {
        lockTable.lock(tableId);
    }
}
