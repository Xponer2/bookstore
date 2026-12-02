package com.ua.bookstore.web.dto;

import java.time.Instant;

public record CommentDto(String id,
                         Long bookId,
                         String author,
                         int rating,
                         String text,
                         Instant createdAt) {
}
