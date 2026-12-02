package com.ua.bookstore.service;

import com.ua.bookstore.web.dto.BookCardDto;
import com.ua.bookstore.web.dto.BookDetailDto;
import com.ua.bookstore.web.dto.BookRequest;
import com.ua.bookstore.web.dto.GenreStatsDto;
import com.ua.bookstore.web.dto.PageDto;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BookService {
    List<BookCardDto> findAll(String genre);
    PageDto<BookCardDto> findPage(Pageable pageable);
    BookDetailDto findById(Long id);
    BookDetailDto create(BookRequest request);
    BookDetailDto update(Long id, BookRequest request);
    void delete(Long id);
    List<BookCardDto> findClassics();
    GenreStatsDto genreStats(String genre);
    List<BookCardDto> search(String query);
}
