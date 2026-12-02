package com.ua.bookstore.web.dto;

import java.util.List;

public record PageDto<T>(List<T> content,
                         int page,
                         int size,
                         long totalElements,
                         int totalPages) {
}
