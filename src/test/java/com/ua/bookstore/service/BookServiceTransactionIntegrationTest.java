package com.ua.bookstore.service;

import com.ua.bookstore.TestcontainersConfiguration;
import com.ua.bookstore.domain.Book;
import com.ua.bookstore.repository.BookRepository;
import com.ua.bookstore.repository.mongo.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/**
 * Перевіряє @Transactional на BookServiceImpl.delete проти справжнього Postgres.
 * Репозиторій коментарів підмінено, щоб змоделювати збій Mongo посередині видалення.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BookServiceTransactionIntegrationTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository books;

    @Autowired
    private JdbcTemplate jdbc;

    @MockBean
    private CommentRepository comments;

    @BeforeEach
    void cleanBooks() {
        jdbc.execute("TRUNCATE TABLE books RESTART IDENTITY");
    }

    private long givenBook() {
        return books.save(new Book(null, "Кобзар", "Тарас Шевченко", new BigDecimal("250.00"), 1840,
                null, "Перша збірка", "Поезія")).getId();
    }

    @Test
    void delete_rollsBackPostgresWhenCommentCleanupFails() {
        long id = givenBook();
        doThrow(new RuntimeException("Mongo недоступна")).when(comments).deleteByBookId(id);

        assertThatThrownBy(() -> bookService.delete(id)).hasMessage("Mongo недоступна");

        assertThat(books.findById(id)).isPresent();
    }

    @Test
    void delete_removesBookWhenCommentCleanupSucceeds() {
        long id = givenBook();

        bookService.delete(id);

        assertThat(books.findById(id)).isEmpty();
        verify(comments).deleteByBookId(id);
    }
}
