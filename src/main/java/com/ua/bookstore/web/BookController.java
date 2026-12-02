package com.ua.bookstore.web;

import com.ua.bookstore.service.BookService;
import com.ua.bookstore.web.dto.BookCardDto;
import com.ua.bookstore.web.dto.BookDetailDto;
import com.ua.bookstore.web.dto.BookRequest;
import com.ua.bookstore.web.dto.GenreStatsDto;
import com.ua.bookstore.web.dto.PageDto;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public List<BookCardDto> list(@RequestParam(required = false) String genre) {
        return bookService.findAll(genre);
    }

    @GetMapping("/page")
    public PageDto<BookCardDto> page(@PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC)
                                     Pageable pageable) {
        return bookService.findPage(pageable);
    }

    @GetMapping("/search")
    public List<BookCardDto> search(@RequestParam String q) {
        return bookService.search(q);
    }

    @GetMapping("/classics")
    public List<BookCardDto> classics() {
        return bookService.findClassics();
    }

    @GetMapping("/stats")
    public GenreStatsDto stats(@RequestParam String genre) {
        return bookService.genreStats(genre);
    }

    @GetMapping("/{id}")
    public BookDetailDto getOne(@PathVariable Long id) {
        return bookService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookDetailDto create(@Valid @RequestBody BookRequest request) {
        return bookService.create(request);
    }

    @PutMapping("/{id}")
    public BookDetailDto update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return bookService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
