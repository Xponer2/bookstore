package com.ua.bookstore;

import com.ua.bookstore.repository.BookRepository;
import com.ua.bookstore.repository.jpa.JpaBookRepositoryAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BookstoreApplicationTests {

    @Autowired
    private BookRepository repository;

    @Test
    void contextLoads() {
    }

    @Test
    void bookRepositoryIsJpaAdapter() {
        assertThat(repository).isInstanceOf(JpaBookRepositoryAdapter.class);
    }
}
