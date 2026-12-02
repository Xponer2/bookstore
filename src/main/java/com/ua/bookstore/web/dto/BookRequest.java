package com.ua.bookstore.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BookRequest(
        @NotBlank(message = "назва обов'язкова")
        @Size(max = 255, message = "назва не довша за 255 символів")
        String title,

        @NotBlank(message = "автор обов'язковий")
        @Size(max = 255, message = "автор не довший за 255 символів")
        String author,

        @NotNull(message = "ціна обов'язкова")
        @Positive(message = "ціна має бути додатною")
        BigDecimal price,

        @Positive(message = "рік має бути додатним")
        Integer year,

        @Size(max = 100, message = "жанр не довший за 100 символів")
        String genre,

        @Size(max = 255, message = "посилання на обкладинку не довше за 255 символів")
        String coverUrl,

        @Size(max = 1000, message = "опис не довший за 1000 символів")
        String description) {
}
