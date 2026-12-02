package com.ua.bookstore.service.mapper;

import com.ua.bookstore.domain.Comment;
import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import org.springframework.stereotype.Component;

@Component
public class CommentMapper {

    public CommentDto toDto(Comment comment) {
        return new CommentDto(
                comment.getId(),
                comment.getBookId(),
                comment.getAuthor(),
                comment.getRating(),
                comment.getText(),
                comment.getCreatedAt());
    }

    public Comment toDomain(CommentRequest request) {
        Comment comment = new Comment();
        comment.setAuthor(request.author());
        comment.setRating(request.rating());
        comment.setText(request.text());
        return comment;
    }
}
