package com.ua.bookstore.service;

import com.ua.bookstore.domain.Comment;
import com.ua.bookstore.domain.Reply;
import com.ua.bookstore.exception.BookNotFoundException;
import com.ua.bookstore.exception.CommentNotFoundException;
import com.ua.bookstore.repository.BookRepository;
import com.ua.bookstore.repository.mongo.CommentRepository;
import com.ua.bookstore.service.mapper.CommentMapper;
import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import com.ua.bookstore.web.dto.ReplyRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentRepository comments;
    private final BookRepository books;
    private final CommentMapper mapper;

    public CommentServiceImpl(CommentRepository comments, BookRepository books, CommentMapper mapper) {
        this.comments = comments;
        this.books = books;
        this.mapper = mapper;
    }

    @Override
    public List<CommentDto> findByBook(Long bookId) {
        requireBook(bookId);
        return comments.findByBookIdOrderByCreatedAtDescIdDesc(bookId).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public List<CommentDto> findByReplyAuthor(Long bookId, String replyAuthor) {
        requireBook(bookId);
        return comments.findByBookIdAndRepliesAuthorOrderByCreatedAtDescIdDesc(bookId, replyAuthor).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public CommentDto findById(Long bookId, String commentId) {
        requireBook(bookId);
        return mapper.toDto(requireComment(bookId, commentId));
    }

    @Override
    public CommentDto add(Long bookId, CommentRequest request) {
        requireBook(bookId);
        Comment comment = mapper.toDomain(request);
        comment.setId(null);
        comment.setBookId(bookId);
        comment.setCreatedAt(Instant.now());
        return mapper.toDto(comments.save(comment));
    }

    @Override
    public CommentDto addReply(Long bookId, String commentId, ReplyRequest request) {
        requireBook(bookId);
        Comment comment = requireComment(bookId, commentId);
        comment.getReplies().add(new Reply(request.author(), request.text(), Instant.now()));
        return mapper.toDto(comments.save(comment));
    }

    @Override
    public CommentDto update(Long bookId, String commentId, CommentRequest request) {
        requireBook(bookId);
        Comment comment = requireComment(bookId, commentId);
        comment.setAuthor(request.author());
        comment.setRating(request.rating());
        comment.setText(request.text());
        return mapper.toDto(comments.save(comment));
    }

    @Override
    public void delete(Long bookId, String commentId) {
        requireBook(bookId);
        comments.delete(requireComment(bookId, commentId));
    }

    private void requireBook(Long bookId) {
        if (books.findById(bookId).isEmpty()) {
            throw new BookNotFoundException(bookId);
        }
    }

    private Comment requireComment(Long bookId, String commentId) {
        return comments.findByIdAndBookId(commentId, bookId)
                .orElseThrow(() -> new CommentNotFoundException(commentId));
    }
}
