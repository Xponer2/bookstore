package com.ua.bookstore.web.dto;

import java.time.Instant;
import java.util.List;

public record CommentDto(String id,
                         Long bookId,
                         String author,
                         int rating,
                         String text,
                         Instant createdAt,
                         List<ReplyDto> replies) {
}
