package com.ua.bookstore.exception;

public class BookNotFoundException extends NotFoundException {

    public BookNotFoundException(Long id) {
        super("Книгу з id=" + id + " не знайдено");
    }
}
