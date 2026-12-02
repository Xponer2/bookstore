package com.ua.bookstore.repository;

import com.ua.bookstore.domain.Book;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
@Profile("inmemory")
public class InMemoryBookRepository implements BookRepository {

    private static final int CLASSIC_BEFORE_YEAR = 1950;

    private final Map<Long, Book> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public List<Book> findAll() {
        return storage.values().stream()
                .sorted(Comparator.comparing(Book::getId))
                .toList();
    }

    @Override
    public Page<Book> findAll(Pageable pageable) {
        List<Book> all = findAll();
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = Math.min(from + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(from, to), pageable, all.size());
    }

    @Override
    public Optional<Book> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Book save(Book book) {
        if (book.getId() == null) {
            book.setId(sequence.incrementAndGet());
        }
        storage.put(book.getId(), book);
        return book;
    }

    @Override
    public List<Book> findByGenre(String genre) {
        return storage.values().stream()
                .filter(book -> genre.equalsIgnoreCase(book.getGenre()))
                .sorted(Comparator.comparing(Book::getId))
                .toList();
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public List<Book> findClassics() {
        return storage.values().stream()
                .filter(book -> book.getYear() != null && book.getYear() < CLASSIC_BEFORE_YEAR)
                .sorted(Comparator.comparing(Book::getYear).thenComparing(Book::getId))
                .toList();
    }

    @Override
    public int countByGenre(String genre) {
        return findByGenre(genre).size();
    }

    @Override
    public List<Book> search(String query) {
        List<String> words = Arrays.stream(query.toLowerCase().split("\\s+"))
                .filter(word -> !word.isBlank())
                .toList();
        if (words.isEmpty()) {
            return List.of();
        }
        return findAll().stream()
                .filter(book -> {
                    List<String> bookWords = Arrays.asList(searchableText(book).split("[^\\p{L}\\p{N}]+"));
                    return bookWords.containsAll(words);
                })
                .toList();
    }

    private static String searchableText(Book book) {
        return (Objects.toString(book.getTitle(), "") + " "
                + Objects.toString(book.getAuthor(), "") + " "
                + Objects.toString(book.getDescription(), "")).toLowerCase();
    }
}
