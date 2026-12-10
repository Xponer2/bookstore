package com.ua.bookstore.service.mapper;

import com.ua.bookstore.domain.Comment;
import com.ua.bookstore.domain.Reply;
import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import com.ua.bookstore.web.dto.ReplyDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommentMapper {

    public CommentDto toDto(Comment comment) {
        List<Reply> replies = comment.getReplies() == null ? List.of() : comment.getReplies();
        return new CommentDto(
                comment.getId(),
                comment.getBookId(),
                comment.getAuthor(),
                comment.getRating(),
                comment.getText(),
                comment.getCreatedAt(),
                replies.stream().map(this::toDto).toList());
    }

    public ReplyDto toDto(Reply reply) {
        return new ReplyDto(reply.getAuthor(), reply.getText(), reply.getCreatedAt());
    }

    public Comment toDomain(CommentRequest request) {
        Comment comment = new Comment();
        comment.setAuthor(request.author());
        comment.setRating(request.rating());
        comment.setText(request.text());
        return comment;
    }
}
