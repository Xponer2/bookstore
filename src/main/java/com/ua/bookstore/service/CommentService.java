package com.ua.bookstore.service;

import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import com.ua.bookstore.web.dto.ReplyRequest;

import java.util.List;

public interface CommentService {
    List<CommentDto> findByBook(Long bookId);
    List<CommentDto> findByReplyAuthor(Long bookId, String replyAuthor);
    CommentDto findById(Long bookId, String commentId);
    CommentDto add(Long bookId, CommentRequest request);
    CommentDto addReply(Long bookId, String commentId, ReplyRequest request);
    CommentDto update(Long bookId, String commentId, CommentRequest request);
    void delete(Long bookId, String commentId);
}
