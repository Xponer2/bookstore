package com.ua.bookstore.service;

import com.ua.bookstore.domain.Book;
import com.ua.bookstore.domain.Comment;
import com.ua.bookstore.exception.BookNotFoundException;
import com.ua.bookstore.exception.CommentNotFoundException;
import com.ua.bookstore.repository.BookRepository;
import com.ua.bookstore.repository.mongo.CommentRepository;
import com.ua.bookstore.service.mapper.CommentMapper;
import com.ua.bookstore.web.dto.CommentDto;
import com.ua.bookstore.web.dto.CommentRequest;
import com.ua.bookstore.web.dto.ReplyRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CommentServiceImplTest {

    private final CommentRepository comments = mock(CommentRepository.class);
    private final BookRepository books = mock(BookRepository.class);
    private final CommentService service = new CommentServiceImpl(comments, books, new CommentMapper());

    private static Comment comment(String id, String author) {
        return new Comment(id, 1L, author, 5, "Чудова книга", Instant.parse("2026-12-01T10:00:00Z"));
    }

    private void bookExists(Long id) {
        when(books.findById(id)).thenReturn(Optional.of(new Book()));
    }

    @Test
    void add_savesCommentForExistingBook() {
        bookExists(1L);
        when(comments.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId("c1");
            return c;
        });

        CommentDto dto = service.add(1L, new CommentRequest("Олена", 4, "Сподобалось"));

        assertThat(dto.id()).isEqualTo("c1");
        assertThat(dto.bookId()).isEqualTo(1L);
        assertThat(dto.rating()).isEqualTo(4);
        assertThat(dto.createdAt()).isNotNull();
    }

    @Test
    void add_toMissingBook_throwsAndDoesNotSave() {
        when(books.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.add(999L, new CommentRequest("Олена", 4, "Текст")))
                .isInstanceOf(BookNotFoundException.class);
        verifyNoInteractions(comments);
    }

    @Test
    void findByBook_returnsCommentsFromMongo() {
        bookExists(1L);
        when(comments.findByBookIdOrderByCreatedAtDescIdDesc(1L))
                .thenReturn(List.of(comment("c2", "Ігор"), comment("c1", "Олена")));

        assertThat(service.findByBook(1L)).extracting(CommentDto::author).containsExactly("Ігор", "Олена");
    }

    @Test
    void findById_ofAnotherBook_throwsCommentNotFound() {
        bookExists(1L);
        when(comments.findByIdAndBookId("c1", 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L, "c1"))
                .isInstanceOf(CommentNotFoundException.class)
                .hasMessageContaining("c1");
    }

    @Test
    void update_changesFieldsButKeepsCreatedAt() {
        bookExists(1L);
        Comment existing = comment("c1", "Олена");
        when(comments.findByIdAndBookId("c1", 1L)).thenReturn(Optional.of(existing));
        when(comments.save(existing)).thenReturn(existing);

        CommentDto dto = service.update(1L, "c1", new CommentRequest("Олена К.", 3, "Змінила думку"));

        assertThat(dto.author()).isEqualTo("Олена К.");
        assertThat(dto.rating()).isEqualTo(3);
        assertThat(dto.createdAt()).isEqualTo(Instant.parse("2026-12-01T10:00:00Z"));
    }

    @Test
    void addReply_appendsReplyInsideCommentAndSavesIt() {
        bookExists(1L);
        Comment existing = comment("c1", "Олена");
        when(comments.findByIdAndBookId("c1", 1L)).thenReturn(Optional.of(existing));
        when(comments.save(existing)).thenReturn(existing);

        CommentDto dto = service.addReply(1L, "c1", new ReplyRequest("Ігор", "Згоден"));

        assertThat(dto.replies()).hasSize(1);
        assertThat(dto.replies().get(0).author()).isEqualTo("Ігор");
        assertThat(dto.replies().get(0).createdAt()).isNotNull();
        verify(comments).save(existing);
    }

    @Test
    void addReply_toMissingComment_throwsAndDoesNotSave() {
        bookExists(1L);
        when(comments.findByIdAndBookId("nope", 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addReply(1L, "nope", new ReplyRequest("Ігор", "Текст")))
                .isInstanceOf(CommentNotFoundException.class);
        verify(comments, never()).save(any());
    }

    @Test
    void findByReplyAuthor_usesNestedFieldQuery() {
        bookExists(1L);
        when(comments.findByBookIdAndRepliesAuthorOrderByCreatedAtDescIdDesc(1L, "Ігор"))
                .thenReturn(List.of(comment("c1", "Олена")));

        assertThat(service.findByReplyAuthor(1L, "Ігор")).extracting(CommentDto::id).containsExactly("c1");
    }

    @Test
    void delete_removesExistingComment() {
        bookExists(1L);
        Comment existing = comment("c1", "Олена");
        when(comments.findByIdAndBookId("c1", 1L)).thenReturn(Optional.of(existing));

        service.delete(1L, "c1");

        verify(comments).delete(existing);
    }
}
