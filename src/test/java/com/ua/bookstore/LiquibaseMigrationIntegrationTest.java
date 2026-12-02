package com.ua.bookstore;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LiquibaseMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void allChangeSetsAppliedOnceInOrder() {
        List<String> ids = jdbc.queryForList(
                "SELECT id FROM databasechangelog ORDER BY orderexecuted", String.class);

        assertThat(ids).containsExactly(
                "001-create-books",
                "002-seed-books",
                "003-seed-more-books",
                "004-classic-books-view",
                "004-count-books-by-genre-function",
                "005-books-full-text-search");
    }

    @Test
    void viewAndFunctionExist() {
        assertThat(count("SELECT count(*) FROM information_schema.views WHERE table_name = 'classic_books'"))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM pg_proc WHERE proname = 'count_books_by_genre'"))
                .isEqualTo(1);
    }

    @Test
    void fullTextSearchColumnIndexAndTriggerExist() {
        assertThat(count("SELECT count(*) FROM information_schema.columns "
                + "WHERE table_name = 'books' AND column_name = 'search_vector' AND data_type = 'tsvector'"))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM pg_indexes "
                + "WHERE indexname = 'idx_books_search_vector' AND indexdef LIKE '%USING gin%'"))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM pg_trigger WHERE tgname = 'trg_books_search_vector'"))
                .isEqualTo(1);
    }

    private int count(String sql) {
        Integer n = jdbc.queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }
}
