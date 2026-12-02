package com.ua.bookstore.repository.jpa;

import com.ua.bookstore.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookJpaRepository extends JpaRepository<Book, Long> {

    List<Book> findByGenreIgnoreCase(String genre);

    @Query(value = "SELECT * FROM classic_books ORDER BY publish_year, id", nativeQuery = true)
    List<Book> findClassics();

    @Query(value = "SELECT count_books_by_genre(:genre)", nativeQuery = true)
    int countByGenre(@Param("genre") String genre);

    @Query(value = """
            SELECT * FROM books
            WHERE search_vector @@ plainto_tsquery('simple', :q)
            ORDER BY ts_rank(search_vector, plainto_tsquery('simple', :q)) DESC, id
            """, nativeQuery = true)
    List<Book> searchFullText(@Param("q") String q);
}
