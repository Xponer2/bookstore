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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookServiceImpl implements BookService {

    private final BookRepository repository;
    private final BookMapper mapper;
    private final CommentRepository comments;

    public BookServiceImpl(BookRepository repository, BookMapper mapper, CommentRepository comments) {
        this.repository = repository;
        this.mapper = mapper;
        this.comments = comments;
    }

    @Override
    public List<BookCardDto> findAll(String genre) {
        List<Book> books = (genre == null || genre.isBlank())
                ? repository.findAll()
                : repository.findByGenre(genre);
        return toCards(books);
    }

    @Override
    public PageDto<BookCardDto> findPage(Pageable pageable) {
        Page<Book> page = repository.findAll(pageable);
        return new PageDto<>(toCards(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Override
    public BookDetailDto findById(Long id) {
        Book book = repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
        return mapper.toDetail(book);
    }

    @Override
    @Transactional
    public BookDetailDto create(BookRequest request) {
        Book book = mapper.toDomain(request);
        book.setId(null);
        return mapper.toDetail(repository.save(book));
    }

    @Override
    @Transactional
    public BookDetailDto update(Long id, BookRequest request) {
        repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
        Book book = mapper.toDomain(request);
        book.setId(id);
        return mapper.toDetail(repository.save(book));
    }

    /**
     * Книга в Postgres і її коментарі в Mongo. Якщо видалення коментарів упаде, транзакція Postgres
     * відкотиться і книга залишиться. Сам Mongo ця транзакція не охоплює.
     */
    @Override
    @Transactional
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new BookNotFoundException(id);
        }
        comments.deleteByBookId(id);
    }

    @Override
    public List<BookCardDto> findClassics() {
        return toCards(repository.findClassics());
    }

    @Override
    public GenreStatsDto genreStats(String genre) {
        return new GenreStatsDto(genre, repository.countByGenre(genre));
    }

    @Override
    public List<BookCardDto> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return toCards(repository.search(query.trim()));
    }

    private List<BookCardDto> toCards(List<Book> books) {
        return books.stream()
                .map(mapper::toCard)
                .toList();
    }
}
