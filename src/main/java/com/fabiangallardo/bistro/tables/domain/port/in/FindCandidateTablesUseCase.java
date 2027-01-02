package com.fabiangallardo.bistro.tables.domain.port.in;

import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import java.util.List;

public interface FindCandidateTablesUseCase {

    /** Mesas donde entra el grupo, ordenadas por capacidad e identificador. */
    List<DiningTable> findCandidates(int partySize);
}
