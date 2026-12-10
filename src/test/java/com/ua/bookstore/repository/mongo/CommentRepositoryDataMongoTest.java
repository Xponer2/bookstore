package com.ua.bookstore.repository.mongo;

import com.ua.bookstore.domain.Comment;
import com.ua.bookstore.domain.Reply;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mongo-шар окремо: лише MongoDB, MongoTemplate і Spring Data Mongo-репозиторії, проти справжнього mongo:7.
 * Postgres, контролерів і сервісів тут немає.
 */
@DataMongoTest
@Testcontainers
@TestMethodOrder(MethodOrderer.Random.class)
class CommentRepositoryDataMongoTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    private CommentRepository repository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void startFromEmptyCollection() {
        repository.deleteAll();
    }

    private Comment givenComment(long bookId, String author, String createdAt) {
        return repository.save(new Comment(null, bookId, author, 5, "Текст", Instant.parse(createdAt)));
    }

    @Test
    void save_assignsStringIdAndStoresDocument() {
        Comment saved = givenComment(1L, "Олена", "2026-12-01T10:00:00Z");

        assertThat(saved.getId()).isNotBlank();
        assertThat(repository.findById(saved.getId())).get()
                .extracting(Comment::getAuthor).isEqualTo("Олена");
        assertThat(mongoTemplate.getCollectionNames()).contains("comments");
    }

    @Test
    void findByBookId_returnsOnlyThatBook_newestFirst() {
        givenComment(1L, "Олена", "2026-12-01T10:00:00Z");
        givenComment(1L, "Ігор", "2026-12-03T10:00:00Z");
        givenComment(2L, "Чужий", "2026-12-02T10:00:00Z");

        assertThat(repository.findByBookIdOrderByCreatedAtDescIdDesc(1L))
                .extracting(Comment::getAuthor)
                .containsExactly("Ігор", "Олена");
    }

    @Test
    void findByIdAndBookId_doesNotFindCommentThroughAnotherBook() {
        Comment saved = givenComment(1L, "Олена", "2026-12-01T10:00:00Z");

        assertThat(repository.findByIdAndBookId(saved.getId(), 1L)).isPresent();
        assertThat(repository.findByIdAndBookId(saved.getId(), 2L)).isEmpty();
    }

    @Test
    void update_changesExistingDocument() {
        Comment saved = givenComment(1L, "Олена", "2026-12-01T10:00:00Z");
        saved.setText("Змінений текст");
        repository.save(saved);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById(saved.getId())).get()
                .extracting(Comment::getText).isEqualTo("Змінений текст");
    }

    @Test
    void deleteByBookId_removesOnlyThatBook() {
        givenComment(1L, "Олена", "2026-12-01T10:00:00Z");
        givenComment(1L, "Ігор", "2026-12-02T10:00:00Z");
        givenComment(2L, "Марта", "2026-12-03T10:00:00Z");

        repository.deleteByBookId(1L);

        assertThat(repository.findAll()).extracting(Comment::getAuthor).containsExactly("Марта");
    }

    @Test
    void replies_areStoredInsideTheSameDocument() {
        Comment saved = givenComment(1L, "Олена", "2026-12-01T10:00:00Z");
        saved.getReplies().add(new Reply("Ігор", "Згоден", Instant.parse("2026-12-02T10:00:00Z")));
        repository.save(saved);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById(saved.getId())).get()
                .satisfies(c -> assertThat(c.getReplies()).extracting(Reply::getAuthor).containsExactly("Ігор"));
    }

    @Test
    void findByRepliesAuthor_queriesNestedField() {
        Comment withReply = givenComment(1L, "Олена", "2026-12-01T10:00:00Z");
        withReply.getReplies().add(new Reply("Ігор", "Згоден", Instant.parse("2026-12-02T10:00:00Z")));
        repository.save(withReply);
        givenComment(1L, "Марта", "2026-12-03T10:00:00Z");

        assertThat(repository.findByBookIdAndRepliesAuthorOrderByCreatedAtDescIdDesc(1L, "Ігор"))
                .extracting(Comment::getId)
                .containsExactly(withReply.getId());
        assertThat(repository.findByBookIdAndRepliesAuthorOrderByCreatedAtDescIdDesc(2L, "Ігор")).isEmpty();
    }
}
