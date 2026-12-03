package com.ua.bookstore.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.bookstore.TestcontainersConfiguration;
import com.ua.bookstore.domain.Book;
import com.ua.bookstore.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BookApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE TABLE books RESTART IDENTITY");
    }

    private void givenBooks(int count) {
        for (int i = 1; i <= count; i++) {
            repository.save(new Book(null, "Книга " + i, "Автор", new BigDecimal(100 + i * 10), 2000 + i,
                    null, "Опис", i % 2 == 0 ? "Роман" : "Поезія"));
        }
    }

    @Test
    void page_firstAndSecondPagesAreDifferent() throws Exception {
        givenBooks(7);

        mockMvc.perform(get("/api/books/page").param("page", "0").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3));

        mockMvc.perform(get("/api/books/page").param("page", "1").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(4))
                .andExpect(jsonPath("$.content[2].id").value(6))
                .andExpect(jsonPath("$.page").value(1));
    }

    @Test
    void page_sortsByPriceDesc() throws Exception {
        givenBooks(5);

        mockMvc.perform(get("/api/books/page").param("size", "2").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Книга 5"))
                .andExpect(jsonPath("$.content[0].price").value(150.0))
                .andExpect(jsonPath("$.content[1].title").value("Книга 4"));
    }

    @Test
    void page_unknownSortField_returns400() throws Exception {
        mockMvc.perform(get("/api/books/page").param("sort", "foo,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Неможливо сортувати за полем 'foo'"));
    }

    @Test
    void list_filtersByGenre() throws Exception {
        givenBooks(5);

        mockMvc.perform(get("/api/books").param("genre", "роман"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void classicsAndStats_useViewAndFunction() throws Exception {
        repository.save(new Book(null, "Кобзар", "Тарас Шевченко", new BigDecimal("250.00"), 1840,
                null, "Поезії", "Поезія"));
        repository.save(new Book(null, "Інтернат", "Сергій Жадан", new BigDecimal("350.00"), 2017,
                null, "Роман", "Сучасна проза"));

        mockMvc.perform(get("/api/books/classics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Кобзар"));

        mockMvc.perform(get("/api/books/stats").param("genre", "поезія"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookCount").value(1));
    }

    @Test
    void search_goesThroughAllLayers() throws Exception {
        repository.save(new Book(null, "Тигролови", "Іван Багряний", new BigDecimal("320.00"), 1944,
                null, "Пригоди в тайзі", "Пригоди"));

        mockMvc.perform(get("/api/books/search").param("q", "багряний"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Тигролови"));

        mockMvc.perform(get("/api/books/search").param("q", "немаєтакогослова"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void createReadUpdateDelete_againstPostgres() throws Exception {
        String body = """
                {"title":"Тестова книга","author":"Тест Автор","price":111.50,"year":2026,
                 "genre":"Тест","coverUrl":"/covers/test.jpg","description":"Опис"}
                """;

        String created = mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Тестова книга"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/books/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026));

        mockMvc.perform(put("/api/books/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("Тестова книга", "Оновлена книга")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Оновлена книга"));

        mockMvc.perform(delete("/api/books/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
