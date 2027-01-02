package com.fabiangallardo.bistro.tables.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import com.fabiangallardo.bistro.tables.domain.port.out.DiningTableRepository;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FindCandidateTablesTest {

    private final List<Long> locked = new ArrayList<>();

    private final DiningTableRepository repository = new DiningTableRepository() {
        @Override
        public List<DiningTable> findByMinimumCapacity(int capacity) {
            return List.of(
                            new DiningTable(7L, "M7", 6),
                            new DiningTable(3L, "M3", 4),
                            new DiningTable(2L, "M2", 4),
                            new DiningTable(1L, "M1", 2))
                    .stream()
                    .filter(table -> table.capacity() >= capacity)
                    .toList();
        }

        @Override
        public void lock(long tableId) {
            locked.add(tableId);
        }
    };

    @Test
    void findCandidates_whenTablesAreUnordered_thenSortsByCapacityAndId() {
        var candidates = new FindCandidateTablesService(repository).findCandidates(3);

        assertThat(candidates).extracting(DiningTable::id).containsExactly(2L, 3L, 7L);
    }

    @Test
    void findCandidates_whenNoTableIsBigEnough_thenReturnsEmpty() {
        assertThat(new FindCandidateTablesService(repository).findCandidates(20))
                .isEmpty();
    }

    @Test
    void lock_whenCalled_thenDelegatesToRepository() {
        new LockTableService(repository).lock(3L);

        assertThat(locked).containsExactly(3L);
    }
}
