package com.fabiangallardo.bistro.tables.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fabiangallardo.bistro.TestcontainersConfig;
import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import com.fabiangallardo.bistro.tables.domain.port.in.FindCandidateTablesUseCase;
import com.fabiangallardo.bistro.tables.domain.port.in.LockTableUseCase;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class DiningTableRepositoryIntegrationTest {

    @Autowired
    private FindCandidateTablesUseCase findCandidates;

    @Autowired
    private LockTableUseCase lockTable;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transaction;

    @BeforeEach
    void setUp() {
        transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> jdbc.update("delete from tables.dining_table"));
    }

    @Test
    void findCandidates_whenTablesExist_thenReturnsBigEnoughOnesByCapacityAndId() {
        var big = insert("M1", 6);
        var first = insert("M2", 4);
        insert("M3", 2);
        var second = insert("M4", 4);

        var candidates = findCandidates.findCandidates(3);

        assertThat(candidates).extracting(DiningTable::id).containsExactly(first, second, big);
        assertThat(candidates).extracting(DiningTable::tableNumber).containsExactly("M2", "M4", "M1");
    }

    @Test
    void insert_whenTableNumberIsRepeated_thenFails() {
        insert("M1", 2);

        assertThatThrownBy(() -> insert("M1", 4)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void insert_whenCapacityIsZero_thenFails() {
        assertThatThrownBy(() -> insert("M1", 0)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void lock_whenThereIsNoTransaction_thenFails() {
        var id = insert("M1", 2);

        assertThatThrownBy(() -> lockTable.lock(id)).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void lock_whenInsideATransaction_thenHoldsTheRowUntilItEnds() {
        var id = insert("M1", 2);

        transaction.executeWithoutResult(status -> {
            lockTable.lock(id);

            assertThatThrownBy(() -> inAnotherThread(() ->
                            jdbc.queryForList("select id from tables.dining_table where id = ? for update nowait", id)))
                    .hasRootCauseMessage("ERROR: could not obtain lock on row in relation \"dining_table\"");
        });
    }

    @Test
    void lock_whenAnotherTransactionHoldsTheRow_thenGivesUpAfterFiveSeconds() {
        var id = insert("M1", 2);

        transaction.executeWithoutResult(status -> {
            lockTable.lock(id);
            var start = System.nanoTime();

            assertThatThrownBy(() -> inAnotherThread(() -> {
                        lockTable.lock(id);
                        return id;
                    }))
                    .hasCauseInstanceOf(DataAccessException.class);
            assertThat(Duration.ofNanos(System.nanoTime() - start))
                    .isBetween(Duration.ofSeconds(4), Duration.ofSeconds(9));
        });
    }

    private <T> T inAnotherThread(java.util.function.Supplier<T> work) {
        return CompletableFuture.supplyAsync(() -> transaction.execute(status -> work.get()))
                .orTimeout(15, TimeUnit.SECONDS)
                .join();
    }

    private long insert(String tableNumber, int capacity) {
        return java.util.Objects.requireNonNull(transaction.execute(status -> jdbc.queryForObject(
                "insert into tables.dining_table (table_number, capacity) values (?, ?) returning id",
                Long.class,
                tableNumber,
                capacity)));
    }
}
