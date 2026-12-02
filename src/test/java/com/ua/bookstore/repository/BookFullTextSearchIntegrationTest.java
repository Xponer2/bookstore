package com.ua.bookstore.repository;

import com.ua.bookstore.TestcontainersConfiguration;
import com.ua.bookstore.domain.Book;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BookFullTextSearchIntegrationTest {

    @Autowired
    private BookRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE TABLE books RESTART IDENTITY");
    }

    private Book givenBook(String title, String author, String description) {
        return repository.save(new Book(null, title, author, new BigDecimal("100.00"), 2000,
                null, description, "Роман"));
    }

    @Test
    void findsByWordFromTitleAuthorAndDescription() {
        givenBook("Тигролови", "Іван Багряний", "Пригоди в тайзі");
        givenBook("Інтернат", "Сергій Жадан", "Три дні зими");

        assertThat(repository.search("тигролови")).extracting(Book::getTitle).containsExactly("Тигролови");
        assertThat(repository.search("Жадан")).extracting(Book::getTitle).containsExactly("Інтернат");
        assertThat(repository.search("тайзі")).extracting(Book::getTitle).containsExactly("Тигролови");
    }

    @Test
    void searchesWholeWordsNotSubstrings() {
        givenBook("Кобзар", "Тарас Шевченко", "Поезії");

        assertThat(repository.search("кобз")).isEmpty();
        assertThat(repository.search("КОБЗАР")).hasSize(1);
    }

    @Test
    void severalWordsNarrowResult() {
        givenBook("Море", "Автор", "Книга про синє море");
        givenBook("Море і місто", "Автор", "Книга про місто біля моря");

        assertThat(repository.search("море")).hasSize(2);
        assertThat(repository.search("море місто")).extracting(Book::getTitle).containsExactly("Море і місто");
    }

    @Test
    void ranksMoreRelevantBookFirst() {
        givenBook("Подорож", "Автор", "Одного разу згадали дракон");
        givenBook("Дракон", "Автор", "Дракон летить, дракон співає");

        assertThat(repository.search("дракон")).extracting(Book::getTitle).containsExactly("Дракон", "Подорож");
    }

    @Test
    void triggerUpdatesSearchVectorOnUpdate() {
        Book book = givenBook("Стара назва", "Автор", "Опис");
        book.setTitle("Нова назва");
        repository.save(book);

        assertThat(repository.search("нова")).hasSize(1);
        assertThat(repository.search("стара")).isEmpty();
    }

    @Test
    void searchEndpoint_goesThroughAllLayers() throws Exception {
        givenBook("Тигролови", "Іван Багряний", "Пригоди в тайзі");

        mockMvc.perform(get("/api/books/search").param("q", "багряний"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Тигролови"));

        mockMvc.perform(get("/api/books/search").param("q", "немаєтакогослова"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
