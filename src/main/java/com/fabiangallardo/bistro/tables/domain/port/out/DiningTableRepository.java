package com.fabiangallardo.bistro.tables.domain.port.out;

import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import java.util.List;

public interface DiningTableRepository {

    List<DiningTable> findByMinimumCapacity(int capacity);

    void lock(long tableId);
}
