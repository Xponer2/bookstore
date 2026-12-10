package com.ua.bookstore.web.dto;

import java.time.Instant;

public record ReplyDto(String author,
                       String text,
                       Instant createdAt) {
}
