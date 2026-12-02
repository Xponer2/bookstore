package com.ua.bookstore.web;

import com.ua.bookstore.exception.BookNotFoundException;
import com.ua.bookstore.service.BookService;
import com.ua.bookstore.web.dto.BookCardDto;
import com.ua.bookstore.web.dto.BookDetailDto;
import com.ua.bookstore.web.dto.GenreStatsDto;
import com.ua.bookstore.web.dto.PageDto;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
class BookControllerTest {

    private static final String VALID_BODY = """
            {"title":"Тигролови","author":"Іван Багряний","price":320.00,"year":1944,
             "genre":"Пригоди","coverUrl":"/covers/tyhrolovy.jpg","description":"Пригодницький роман."}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookService bookService;

    private static BookDetailDto tyhrolovy(Long id) {
        return new BookDetailDto(id, "Тигролови", "Іван Багряний", new BigDecimal("320.00"), 1944,
                "/covers/tyhrolovy.jpg", "Пригодницький роман.", "Пригоди");
    }

    @Test
    void list_returnsBooks() throws Exception {
        when(bookService.findAll(null)).thenReturn(List.of(
                new BookCardDto(1L, "Кобзар", "Тарас Шевченко", new BigDecimal("250"), "/covers/kobzar.jpg")));

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Кобзар"))
                .andExpect(jsonPath("$[0].author").value("Тарас Шевченко"));
    }

    @Test
    void list_passesGenreFilter() throws Exception {
        when(bookService.findAll("Поезія")).thenReturn(List.of());

        mockMvc.perform(get("/api/books").param("genre", "Поезія"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(bookService).findAll("Поезія");
    }

    @Test
    void getOne_returnsBook() throws Exception {
        when(bookService.findById(4L)).thenReturn(tyhrolovy(4L));

        mockMvc.perform(get("/api/books/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.year").value(1944));
    }

    @Test
    void getOne_returns404WhenMissing() throws Exception {
        when(bookService.findById(999L)).thenThrow(new BookNotFoundException(999L));

        mockMvc.perform(get("/api/books/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Книгу з id=999 не знайдено"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void getOne_returns400ForNonNumericId() throws Exception {
        mockMvc.perform(get("/api/books/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void create_returns201() throws Exception {
        when(bookService.create(any())).thenReturn(tyhrolovy(24L));

        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(24))
                .andExpect(jsonPath("$.title").value("Тигролови"));
    }

    @Test
    void create_returns400WhenBodyInvalid() throws Exception {
        String invalid = """
                {"title":"","author":"Іван Багряний","price":-5}
                """;

        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Помилка валідації"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details", hasItem("title: назва обов'язкова")))
                .andExpect(jsonPath("$.details", hasItem("price: ціна має бути додатною")));

        verify(bookService, never()).create(any());
    }

    @Test
    void create_returns400WhenJsonMalformed() throws Exception {
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void update_returns200() throws Exception {
        when(bookService.update(eq(4L), any())).thenReturn(tyhrolovy(4L));

        mockMvc.perform(put("/api/books/4").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void update_returns404WhenMissing() throws Exception {
        when(bookService.update(eq(999L), any())).thenThrow(new BookNotFoundException(999L));

        mockMvc.perform(put("/api/books/999").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void update_returns400WhenBodyInvalid() throws Exception {
        mockMvc.perform(put("/api/books/4").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Кобзар\",\"author\":\" \",\"price\":250}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("author: автор обов'язковий")));
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/books/2"))
                .andExpect(status().isNoContent());

        verify(bookService).delete(2L);
    }

    @Test
    void delete_returns404WhenMissing() throws Exception {
        doThrow(new BookNotFoundException(999L)).when(bookService).delete(999L);

        mockMvc.perform(delete("/api/books/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Книгу з id=999 не знайдено"));
    }

    @Test
    void page_buildsPageableFromQueryParams() throws Exception {
        when(bookService.findPage(any())).thenReturn(new PageDto<>(
                List.of(new BookCardDto(22L, "Амадока", "Софія Андрухович", new BigDecimal("480.00"), "/covers/amadoka.jpg")),
                0, 2, 23, 12));

        mockMvc.perform(get("/api/books/page").param("size", "2").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Амадока"))
                .andExpect(jsonPath("$.totalElements").value(23))
                .andExpect(jsonPath("$.totalPages").value(12));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bookService).findPage(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(2);
        assertThat(captor.getValue().getSort().getOrderFor("price").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void page_usesDefaults() throws Exception {
        when(bookService.findPage(any())).thenReturn(new PageDto<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/books/page")).andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bookService).findPage(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(10);
        assertThat(captor.getValue().getSort().getOrderFor("id")).isNotNull();
    }

    @Test
    void search_returnsFoundBooks() throws Exception {
        when(bookService.search("кобзар")).thenReturn(List.of(
                new BookCardDto(1L, "Кобзар", "Тарас Шевченко", new BigDecimal("250"), "/covers/kobzar.jpg")));

        mockMvc.perform(get("/api/books/search").param("q", "кобзар"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Кобзар"));
    }

    @Test
    void search_withoutQuery_returns400() throws Exception {
        mockMvc.perform(get("/api/books/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Відсутній параметр 'q'"));
    }

    @Test
    void classics_returnsBooksFromService() throws Exception {
        when(bookService.findClassics()).thenReturn(List.of(
                new BookCardDto(1L, "Кобзар", "Тарас Шевченко", new BigDecimal("250"), "/covers/kobzar.jpg")));

        mockMvc.perform(get("/api/books/classics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void stats_returnsCountForGenre() throws Exception {
        when(bookService.genreStats("Поезія")).thenReturn(new GenreStatsDto("Поезія", 3));

        mockMvc.perform(get("/api/books/stats").param("genre", "Поезія"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.genre").value("Поезія"))
                .andExpect(jsonPath("$.bookCount").value(3));
    }
}
