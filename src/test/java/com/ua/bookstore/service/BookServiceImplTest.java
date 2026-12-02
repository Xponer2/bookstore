package com.ua.bookstore.service;

import com.ua.bookstore.domain.Book;
import com.ua.bookstore.exception.BookNotFoundException;
import com.ua.bookstore.repository.BookRepository;
import com.ua.bookstore.repository.mongo.CommentRepository;
import com.ua.bookstore.service.mapper.BookMapper;
import com.ua.bookstore.web.dto.BookCardDto;
import com.ua.bookstore.web.dto.BookDetailDto;
import com.ua.bookstore.web.dto.BookRequest;
import com.ua.bookstore.web.dto.GenreStatsDto;
import com.ua.bookstore.web.dto.PageDto;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class BookServiceImplTest {

    private final BookRepository repository = mock(BookRepository.class);
    private final BookMapper mapper = mock(BookMapper.class);
    private final CommentRepository comments = mock(CommentRepository.class);
    private final BookService service = new BookServiceImpl(repository, mapper, comments);

    private static Book kobzar() {
        return new Book(1L, "Кобзар", "Тарас Шевченко", new BigDecimal("250.00"), 1840,
                "/covers/kobzar.jpg", "Перша збірка поетичних творів Шевченка.", "Поезія");
    }

    private static BookCardDto kobzarCard() {
        return new BookCardDto(1L, "Кобзар", "Тарас Шевченко", new BigDecimal("250.00"), "/covers/kobzar.jpg");
    }

    private static BookDetailDto detail(Long id, String title) {
        return new BookDetailDto(id, title, "Автор", new BigDecimal("100.00"), 2000,
                "/covers/x.jpg", "Опис", "Жанр");
    }

    private static BookRequest request() {
        return new BookRequest("Тигролови", "Іван Багряний", new BigDecimal("320.00"), 1944,
                "Пригоди", "/covers/tyhrolovy.jpg", "Пригодницький роман.");
    }

    @Test
    void findById_returnsMappedBook() {
        Book book = kobzar();
        BookDetailDto expected = detail(1L, "Кобзар");
        when(repository.findById(1L)).thenReturn(Optional.of(book));
        when(mapper.toDetail(book)).thenReturn(expected);

        assertThat(service.findById(1L)).isSameAs(expected);
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessageContaining("999");
        verifyNoInteractions(mapper);
    }

    @Test
    void findAll_withoutGenre_returnsAllBooks() {
        Book book = kobzar();
        when(repository.findAll()).thenReturn(List.of(book));
        when(mapper.toCard(book)).thenReturn(kobzarCard());

        assertThat(service.findAll(null)).containsExactly(kobzarCard());
        verify(repository, never()).findByGenre(any());
    }

    @Test
    void findAll_blankGenre_returnsAllBooks() {
        when(repository.findAll()).thenReturn(List.of());

        assertThat(service.findAll("  ")).isEmpty();
        verify(repository, never()).findByGenre(any());
    }

    @Test
    void findAll_withGenre_filtersInRepository() {
        Book book = kobzar();
        when(repository.findByGenre("Поезія")).thenReturn(List.of(book));
        when(mapper.toCard(book)).thenReturn(kobzarCard());

        assertThat(service.findAll("Поезія")).hasSize(1);
        verify(repository, never()).findAll();
    }

    @Test
    void findPage_mapsPageToPageDto() {
        Book book = kobzar();
        Pageable pageable = PageRequest.of(1, 2);
        when(repository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(book), pageable, 5));
        when(mapper.toCard(book)).thenReturn(kobzarCard());

        PageDto<BookCardDto> page = service.findPage(pageable);

        assertThat(page.content()).containsExactly(kobzarCard());
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void create_savesBookWithoutIdAndReturnsSaved() {
        Book fromRequest = new Book();
        fromRequest.setId(77L);
        Book saved = kobzar();
        saved.setId(42L);
        BookDetailDto expected = detail(42L, "Тигролови");
        when(mapper.toDomain(any(BookRequest.class))).thenReturn(fromRequest);
        when(repository.save(fromRequest)).thenReturn(saved);
        when(mapper.toDetail(saved)).thenReturn(expected);

        BookDetailDto result = service.create(request());

        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getId()).isNull();
        assertThat(result).isSameAs(expected);
    }

    @Test
    void update_keepsIdFromPath() {
        Book fromRequest = new Book();
        when(repository.findById(1L)).thenReturn(Optional.of(kobzar()));
        when(mapper.toDomain(any(BookRequest.class))).thenReturn(fromRequest);
        when(repository.save(fromRequest)).thenReturn(fromRequest);
        when(mapper.toDetail(fromRequest)).thenReturn(detail(1L, "Тигролови"));

        BookDetailDto result = service.update(1L, request());

        assertThat(fromRequest.getId()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Тигролови");
    }

    @Test
    void update_throwsWhenNotFound_andDoesNotSave() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request()))
                .isInstanceOf(BookNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void delete_removesBookAndItsComments() {
        when(repository.deleteById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
        verify(comments).deleteByBookId(1L);
    }

    @Test
    void delete_throwsWhenNotFound_andKeepsComments() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L))
                .isInstanceOf(BookNotFoundException.class);
        verifyNoInteractions(comments);
    }

    @Test
    void findClassics_mapsBooksFromView() {
        Book book = kobzar();
        when(repository.findClassics()).thenReturn(List.of(book));
        when(mapper.toCard(book)).thenReturn(kobzarCard());

        assertThat(service.findClassics()).containsExactly(kobzarCard());
    }

    @Test
    void genreStats_usesCountFromRepository() {
        when(repository.countByGenre("Поезія")).thenReturn(3);

        assertThat(service.genreStats("Поезія")).isEqualTo(new GenreStatsDto("Поезія", 3));
    }

    @Test
    void search_trimsQueryAndMapsResults() {
        Book book = kobzar();
        when(repository.search("кобзар")).thenReturn(List.of(book));
        when(mapper.toCard(book)).thenReturn(kobzarCard());

        assertThat(service.search("  кобзар ")).containsExactly(kobzarCard());
    }

    @Test
    void search_blankQuery_returnsEmptyWithoutQueryingDb() {
        assertThat(service.search("   ")).isEmpty();
        verify(repository, never()).search(anyString());
    }
}
