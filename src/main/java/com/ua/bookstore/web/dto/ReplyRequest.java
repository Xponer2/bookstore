package com.ua.bookstore.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyRequest(
        @NotBlank(message = "автор обов'язковий")
        @Size(max = 100, message = "автор не довший за 100 символів")
        String author,

        @NotBlank(message = "текст обов'язковий")
        @Size(max = 2000, message = "текст не довший за 2000 символів")
        String text) {
}
