package com.ua.bookstore.web;

import com.ua.bookstore.exception.BookNotFoundException;
import com.ua.bookstore.exception.CommentNotFoundException;
import com.ua.bookstore.service.CommentService;
import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import com.ua.bookstore.web.dto.ReplyDto;
import com.ua.bookstore.web.dto.ReplyRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CommentService commentService;

    private static CommentDto comment(String id) {
        return new CommentDto(id, 1L, "Олена", 5, "Чудова книга", Instant.parse("2026-12-01T10:00:00Z"), List.of());
    }

    @Test
    void list_returnsCommentsOfBook() throws Exception {
        when(commentService.findByBook(1L)).thenReturn(List.of(comment("c1")));

        mockMvc.perform(get("/api/books/1/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("c1"))
                .andExpect(jsonPath("$[0].rating").value(5));
    }

    @Test
    void add_valid_returns201() throws Exception {
        when(commentService.add(eq(1L), any(CommentRequest.class))).thenReturn(comment("c1"));

        mockMvc.perform(post("/api/books/1/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Олена\",\"rating\":5,\"text\":\"Чудова книга\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookId").value(1));
    }

    @Test
    void add_ratingOutOfRange_returns400() throws Exception {
        mockMvc.perform(post("/api/books/1/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Олена\",\"rating\":9,\"text\":\"Текст\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("rating: оцінка від 1 до 5")));
        verifyNoInteractions(commentService);
    }

    @Test
    void add_toMissingBook_returns404() throws Exception {
        when(commentService.add(eq(999L), any(CommentRequest.class))).thenThrow(new BookNotFoundException(999L));

        mockMvc.perform(post("/api/books/999/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Олена\",\"rating\":5,\"text\":\"Текст\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Книгу з id=999 не знайдено"));
    }

    @Test
    void getOne_missingComment_returns404() throws Exception {
        when(commentService.findById(1L, "nope")).thenThrow(new CommentNotFoundException("nope"));

        mockMvc.perform(get("/api/books/1/comments/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Коментар з id=nope не знайдено"));
    }

    @Test
    void list_withReplyAuthor_usesNestedFieldQuery() throws Exception {
        when(commentService.findByReplyAuthor(1L, "Ігор")).thenReturn(List.of(comment("c1")));

        mockMvc.perform(get("/api/books/1/comments").param("replyAuthor", "Ігор"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("c1"));
        verify(commentService, never()).findByBook(any());
    }

    @Test
    void addReply_valid_returns201() throws Exception {
        CommentDto withReply = new CommentDto("c1", 1L, "Олена", 5, "Чудова книга",
                Instant.parse("2026-12-01T10:00:00Z"),
                List.of(new ReplyDto("Ігор", "Згоден", Instant.parse("2026-12-02T10:00:00Z"))));
        when(commentService.addReply(eq(1L), eq("c1"), any(ReplyRequest.class))).thenReturn(withReply);

        mockMvc.perform(post("/api/books/1/comments/c1/replies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Ігор\",\"text\":\"Згоден\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.replies[0].author").value("Ігор"))
                .andExpect(jsonPath("$.replies[0].text").value("Згоден"));
    }

    @Test
    void addReply_blankText_returns400() throws Exception {
        mockMvc.perform(post("/api/books/1/comments/c1/replies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Ігор\",\"text\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("text: текст обов'язковий")));
        verifyNoInteractions(commentService);
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/books/1/comments/c1"))
                .andExpect(status().isNoContent());
        verify(commentService).delete(1L, "c1");
    }
}
