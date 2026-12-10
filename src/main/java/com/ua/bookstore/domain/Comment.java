package com.ua.bookstore.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document("comments")
@Getter
@Setter
@NoArgsConstructor
public class Comment {

    @Id
    private String id;

    private Long bookId;

    private String author;

    private int rating;

    private String text;

    private Instant createdAt;

    /** Вкладені документи: зберігаються в тому самому документі, без окремої колекції і без JOIN. */
    private List<Reply> replies = new ArrayList<>();

    public Comment(String id, Long bookId, String author, int rating, String text, Instant createdAt) {
        this.id = id;
        this.bookId = bookId;
        this.author = author;
        this.rating = rating;
        this.text = text;
        this.createdAt = createdAt;
    }
}
