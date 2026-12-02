package com.ua.bookstore.repository;

import com.ua.bookstore.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface BookRepository {
    List<Book> findAll();
    Page<Book> findAll(Pageable pageable);
    Optional<Book> findById(Long id);
    Book save(Book book);
    List<Book> findByGenre(String genre);
    boolean deleteById(Long id);
    List<Book> findClassics();
    int countByGenre(String genre);
    List<Book> search(String query);
}
