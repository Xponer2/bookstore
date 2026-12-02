package com.ua.bookstore.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "автор обов'язковий")
        @Size(max = 100, message = "автор не довший за 100 символів")
        String author,

        @NotNull(message = "оцінка обов'язкова")
        @Min(value = 1, message = "оцінка від 1 до 5")
        @Max(value = 5, message = "оцінка від 1 до 5")
        Integer rating,

        @NotBlank(message = "текст обов'язковий")
        @Size(max = 2000, message = "текст не довший за 2000 символів")
        String text) {
}
