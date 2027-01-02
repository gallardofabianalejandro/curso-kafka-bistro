package com.fabiangallardo.bistro.tables.application.usecase;

import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import com.fabiangallardo.bistro.tables.domain.port.in.FindCandidateTablesUseCase;
import com.fabiangallardo.bistro.tables.domain.port.out.DiningTableRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class FindCandidateTablesService implements FindCandidateTablesUseCase {

    private final DiningTableRepository repository;

    public FindCandidateTablesService(DiningTableRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<DiningTable> findCandidates(int partySize) {
        return repository.findByMinimumCapacity(partySize).stream()
                .sorted(Comparator.comparingInt(DiningTable::capacity).thenComparingLong(DiningTable::id))
                .toList();
    }
}
