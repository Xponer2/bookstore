package com.ua.bookstore.web;

import com.ua.bookstore.service.CommentService;
import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books/{bookId}/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public List<CommentDto> list(@PathVariable Long bookId) {
        return commentService.findByBook(bookId);
    }

    @GetMapping("/{commentId}")
    public CommentDto getOne(@PathVariable Long bookId, @PathVariable String commentId) {
        return commentService.findById(bookId, commentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto add(@PathVariable Long bookId, @Valid @RequestBody CommentRequest request) {
        return commentService.add(bookId, request);
    }

    @PutMapping("/{commentId}")
    public CommentDto update(@PathVariable Long bookId, @PathVariable String commentId,
                             @Valid @RequestBody CommentRequest request) {
        return commentService.update(bookId, commentId, request);
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable Long bookId, @PathVariable String commentId) {
        commentService.delete(bookId, commentId);
        return ResponseEntity.noContent().build();
    }
}
