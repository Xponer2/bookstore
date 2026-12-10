package com.ua.bookstore.repository.mongo;

import com.ua.bookstore.domain.Comment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends MongoRepository<Comment, String> {

    List<Comment> findByBookIdOrderByCreatedAtDescIdDesc(Long bookId);

    Optional<Comment> findByIdAndBookId(String id, Long bookId);

    void deleteByBookId(Long bookId);

    /** Запит за вкладеним полем: { bookId: ?, "replies.author": ? }. */
    List<Comment> findByBookIdAndRepliesAuthorOrderByCreatedAtDescIdDesc(Long bookId, String replyAuthor);
}
