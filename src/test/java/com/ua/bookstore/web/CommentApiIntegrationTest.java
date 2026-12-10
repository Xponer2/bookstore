package com.ua.bookstore.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.bookstore.TestcontainersConfiguration;
import com.ua.bookstore.domain.Book;
import com.ua.bookstore.repository.BookRepository;
import com.ua.bookstore.repository.mongo.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestMethodOrder(MethodOrderer.Random.class)
class CommentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository books;

    @Autowired
    private CommentRepository comments;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanBothDatabases() {
        jdbc.execute("TRUNCATE TABLE books RESTART IDENTITY");
        comments.deleteAll();
    }

    private long givenBook(String title) {
        return books.save(new Book(null, title, "Автор", new BigDecimal("100.00"), 2000,
                null, "Опис", "Роман")).getId();
    }

    private String addComment(long bookId, String author, int rating, String text) throws Exception {
        String json = """
                {"author":"%s","rating":%d,"text":"%s"}
                """.formatted(author, rating, text);
        String body = mockMvc.perform(post("/api/books/" + bookId + "/comments")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asText();
    }

    @Test
    void addAndList_newestFirst() throws Exception {
        long bookId = givenBook("Кобзар");
        addComment(bookId, "Олена", 5, "Класика");
        addComment(bookId, "Ігор", 4, "Варто прочитати");

        mockMvc.perform(get("/api/books/" + bookId + "/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].author").value("Ігор"))
                .andExpect(jsonPath("$[1].author").value("Олена"))
                .andExpect(jsonPath("$[0].bookId").value(bookId));
    }

    @Test
    void getUpdateDelete_singleComment() throws Exception {
        long bookId = givenBook("Кобзар");
        String commentId = addComment(bookId, "Олена", 5, "Класика");
        String url = "/api/books/" + bookId + "/comments/" + commentId;

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Класика"));

        mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Олена\",\"rating\":3,\"text\":\"Передумала\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(3))
                .andExpect(jsonPath("$.text").value("Передумала"));

        mockMvc.perform(delete(url))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(url))
                .andExpect(status().isNotFound());
        assertThat(comments.count()).isZero();
    }

    @Test
    void addComment_toMissingBook_returns404() throws Exception {
        mockMvc.perform(post("/api/books/999/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Хтось\",\"rating\":5,\"text\":\"Текст\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Книгу з id=999 не знайдено"));
        assertThat(comments.count()).isZero();
    }

    @Test
    void addComment_invalid_returns400() throws Exception {
        long bookId = givenBook("Кобзар");

        mockMvc.perform(post("/api/books/" + bookId + "/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"\",\"rating\":0,\"text\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("rating: оцінка від 1 до 5")))
                .andExpect(jsonPath("$.details.length()").value(3));
    }

    @Test
    void commentsAreIsolatedPerBook() throws Exception {
        long first = givenBook("Кобзар");
        long second = givenBook("Тигролови");
        String commentId = addComment(first, "Олена", 5, "Класика");

        mockMvc.perform(get("/api/books/" + second + "/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/books/" + second + "/comments/" + commentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void replies_storedInsideComment_andFoundByReplyAuthor() throws Exception {
        long bookId = givenBook("Кобзар");
        String withReply = addComment(bookId, "Олена", 5, "Класика");
        addComment(bookId, "Ігор", 4, "Варто прочитати");

        mockMvc.perform(post("/api/books/" + bookId + "/comments/" + withReply + "/replies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Марта\",\"text\":\"Згодна\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.replies.length()").value(1))
                .andExpect(jsonPath("$.replies[0].author").value("Марта"));

        mockMvc.perform(get("/api/books/" + bookId + "/comments").param("replyAuthor", "Марта"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(withReply));

        assertThat(comments.count()).isEqualTo(2);
    }

    @Test
    void deletingBook_removesItsCommentsFromMongo() throws Exception {
        long bookId = givenBook("Кобзар");
        long otherId = givenBook("Тигролови");
        addComment(bookId, "Олена", 5, "Класика");
        addComment(otherId, "Ігор", 4, "Пригоди");

        mockMvc.perform(delete("/api/books/" + bookId))
                .andExpect(status().isNoContent());

        assertThat(comments.findByBookIdOrderByCreatedAtDescIdDesc(bookId)).isEmpty();
        assertThat(comments.findByBookIdOrderByCreatedAtDescIdDesc(otherId)).hasSize(1);
    }
}
