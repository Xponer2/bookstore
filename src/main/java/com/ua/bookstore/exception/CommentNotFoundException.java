package com.ua.bookstore.exception;

public class CommentNotFoundException extends NotFoundException {

    public CommentNotFoundException(String id) {
        super("Коментар з id=" + id + " не знайдено");
    }
}
