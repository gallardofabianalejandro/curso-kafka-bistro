package com.fabiangallardo.bistro.tables;

import static org.assertj.core.api.Assertions.assertThat;

import com.fabiangallardo.bistro.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@Import(TestcontainersConfig.class)
@ActiveProfiles("production")
class NoSeedIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrate_whenProductionProfile_thenLoadsNoExampleTables() {
        var capacities = jdbc.queryForList("select capacity from tables.dining_table order by capacity", Integer.class);

        assertThat(capacities).isEmpty();
    }
}
