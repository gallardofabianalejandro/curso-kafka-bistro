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
@ActiveProfiles("local")
class LocalSeedIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrate_whenLocalProfile_thenLoadsTheExampleTables() {
        var capacities = jdbc.queryForList("select capacity from tables.dining_table order by capacity", Integer.class);

        assertThat(capacities).containsExactly(2, 2, 4, 4, 6);
    }
}
