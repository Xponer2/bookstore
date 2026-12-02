package com.ua.bookstore.repository;

import com.ua.bookstore.TestcontainersConfiguration;
import com.ua.bookstore.domain.Book;
import com.ua.bookstore.repository.jpa.JpaBookRepositoryAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BookRepositoryIntegrationTest {

    @Autowired
    private BookRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE TABLE books RESTART IDENTITY");
    }

    private Book givenBook(String title, String price, int year, String genre) {
        return repository.save(new Book(null, title, "Автор", new BigDecimal(price), year,
                null, "Опис книги " + title, genre));
    }

    @Test
    void primaryImplementationIsJpaAdapter() {
        assertThat(repository).isInstanceOf(JpaBookRepositoryAdapter.class);
    }

    @Test
    void save_assignsIdAndPersists() {
        Book saved = givenBook("Нова книга", "199.99", 2026, "Роман");

        assertThat(saved.getId()).isEqualTo(1L);
        assertThat(repository.findById(saved.getId())).get()
                .extracting(Book::getPrice).isEqualTo(new BigDecimal("199.99"));
    }

    @Test
    void findAll_returnsOnlyBooksOfThisTest_sortedById() {
        givenBook("Перша", "100.00", 2000, "Роман");
        givenBook("Друга", "200.00", 2001, "Роман");

        assertThat(repository.findAll()).extracting(Book::getTitle).containsExactly("Перша", "Друга");
    }

    @Test
    void findByGenre_ignoresCase() {
        givenBook("Кобзар", "250.00", 1840, "Поезія");
        givenBook("Маруся Чурай", "210.00", 1979, "Поезія");
        givenBook("Тигролови", "320.00", 1944, "Пригоди");

        assertThat(repository.findByGenre("поезія"))
                .extracting(Book::getTitle)
                .containsExactlyInAnyOrder("Кобзар", "Маруся Чурай");
    }

    @Test
    void deleteById_returnsTrueOnlyForExisting() {
        Book book = givenBook("Кобзар", "250.00", 1840, "Поезія");

        assertThat(repository.deleteById(999L)).isFalse();
        assertThat(repository.deleteById(book.getId())).isTrue();
        assertThat(repository.findById(book.getId())).isEmpty();
    }

    @Test
    void findAll_pageable_sortsAndCounts() {
        givenBook("A", "100.00", 2000, "Роман");
        givenBook("B", "500.00", 2000, "Роман");
        givenBook("C", "300.00", 2000, "Роман");
        givenBook("D", "400.00", 2000, "Роман");
        givenBook("E", "200.00", 2000, "Роман");

        Page<Book> page = repository.findAll(PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "price")));

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent()).extracting(Book::getTitle).containsExactly("B", "D");
    }

    @Test
    void findClassics_readsViewWithBooksBefore1950() {
        givenBook("Інтернат", "350.00", 2017, "Сучасна проза");
        givenBook("Тигролови", "320.00", 1944, "Пригоди");
        givenBook("Кобзар", "250.00", 1840, "Поезія");

        assertThat(repository.findClassics()).extracting(Book::getTitle).containsExactly("Кобзар", "Тигролови");
    }

    @Test
    void countByGenre_callsDatabaseFunction() {
        givenBook("Кобзар", "250.00", 1840, "Поезія");
        givenBook("Маруся Чурай", "210.00", 1979, "поезія");
        givenBook("Тигролови", "320.00", 1944, "Пригоди");

        assertThat(repository.countByGenre("ПОЕЗІЯ")).isEqualTo(2);
        assertThat(repository.countByGenre("Фантастика")).isZero();
    }
}
