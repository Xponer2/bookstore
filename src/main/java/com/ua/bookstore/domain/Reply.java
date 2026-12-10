package com.ua.bookstore.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Відповідь на коментар. Окремої колекції немає: відповіді лежать масивом усередині документа Comment.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Reply {

    private String author;

    private String text;

    private Instant createdAt;
}
