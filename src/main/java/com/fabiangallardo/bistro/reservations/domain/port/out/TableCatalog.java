package com.fabiangallardo.bistro.reservations.domain.port.out;

import com.fabiangallardo.bistro.reservations.domain.model.TableCandidate;
import java.util.List;

public interface TableCatalog {

    /** Mesas donde entra el grupo, en el orden en que hay que probarlas. */
    List<TableCandidate> findCandidates(int partySize);

    void lock(long tableId);
}
