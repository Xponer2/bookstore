package com.ua.bookstore.service.mapper;

import com.ua.bookstore.domain.Book;
import com.ua.bookstore.web.dto.BookCardDto;
import com.ua.bookstore.web.dto.BookDetailDto;
import com.ua.bookstore.web.dto.BookRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BookMapperTest {

    private final BookMapper mapper = new BookMapper();

    private static Book kobzar() {
        return new Book(1L, "Кобзар", "Тарас Шевченко", new BigDecimal("250.00"), 1840,
                "/covers/kobzar.jpg", "Перша збірка поетичних творів Шевченка.", "Поезія");
    }

    @Test
    void toCard_takesOnlyCardFields() {
        BookCardDto card = mapper.toCard(kobzar());

        assertThat(card).isEqualTo(new BookCardDto(1L, "Кобзар", "Тарас Шевченко",
                new BigDecimal("250.00"), "/covers/kobzar.jpg"));
    }

    @Test
    void toDetail_takesAllFields() {
        BookDetailDto detail = mapper.toDetail(kobzar());

        assertThat(detail).isEqualTo(new BookDetailDto(1L, "Кобзар", "Тарас Шевченко",
                new BigDecimal("250.00"), 1840, "/covers/kobzar.jpg",
                "Перша збірка поетичних творів Шевченка.", "Поезія"));
    }

    @Test
    void toDomain_copiesRequestWithoutId() {
        BookRequest request = new BookRequest("Тигролови", "Іван Багряний", new BigDecimal("320.00"),
                1944, "Пригоди", "/covers/tyhrolovy.jpg", "Пригодницький роман.");

        Book book = mapper.toDomain(request);

        assertThat(book.getId()).isNull();
        assertThat(book.getTitle()).isEqualTo("Тигролови");
        assertThat(book.getAuthor()).isEqualTo("Іван Багряний");
        assertThat(book.getPrice()).isEqualByComparingTo("320.00");
        assertThat(book.getYear()).isEqualTo(1944);
        assertThat(book.getGenre()).isEqualTo("Пригоди");
        assertThat(book.getCoverUrl()).isEqualTo("/covers/tyhrolovy.jpg");
        assertThat(book.getDescription()).isEqualTo("Пригодницький роман.");
    }
}
