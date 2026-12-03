package com.ua.bookstore.repository;

import com.ua.bookstore.domain.Book;
import com.ua.bookstore.repository.jpa.JpaBookRepositoryAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import(JpaBookRepositoryAdapter.class)
class BookRepositoryDataJpaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private BookRepository repository;

    @Autowired
    private TestEntityManager em;

    @BeforeEach
    void startFromEmptyTable() {
        em.getEntityManager().createQuery("DELETE FROM Book").executeUpdate();
    }

    private Book givenBook(String title, String price, int year, String genre) {
        return persist(new Book(null, title, "Автор", new BigDecimal(price), year, null, "Опис", genre));
    }

    private Book givenBookWithText(String title, String author, String description) {
        return persist(new Book(null, title, author, new BigDecimal("100.00"), 2000, null, description, "Роман"));
    }

    private Book persist(Book book) {
        Book saved = repository.save(book);
        em.flush();
        return saved;
    }

    @Test
    void save_assignsIdAndPersists() {
        Book saved = givenBook("Нова книга", "199.99", 2026, "Роман");
        em.clear();

        assertThat(saved.getId()).isNotNull();
        assertThat(repository.findById(saved.getId())).get()
                .extracting(Book::getPrice).isEqualTo(new BigDecimal("199.99"));
    }

    @Test
    void findAll_returnsOnlyBooksOfThisTest_sortedById() {
        givenBook("Перша", "100.00", 2000, "Роман");
        givenBook("Друга", "200.00", 2001, "Роман");

        assertThat(repository.findAll()).extracting(Book::getTitle).containsExactly("Перша", "Друга");
    }

    @Test
    void findByGenre_ignoresCase() {
        givenBook("Кобзар", "250.00", 1840, "Поезія");
        givenBook("Маруся Чурай", "210.00", 1979, "Поезія");
        givenBook("Тигролови", "320.00", 1944, "Пригоди");

        assertThat(repository.findByGenre("поезія"))
                .extracting(Book::getTitle)
                .containsExactlyInAnyOrder("Кобзар", "Маруся Чурай");
    }

    @Test
    void deleteById_returnsTrueOnlyForExisting() {
        Book book = givenBook("Кобзар", "250.00", 1840, "Поезія");

        assertThat(repository.deleteById(book.getId() + 1)).isFalse();
        assertThat(repository.deleteById(book.getId())).isTrue();
        em.flush();
        assertThat(repository.findById(book.getId())).isEmpty();
    }

    @Test
    void page_returnsRequestedSizeAndTotals() {
        for (int i = 1; i <= 25; i++) {
            givenBook("Книга " + i, "100.00", 2000, "Роман");
        }

        Page<Book> first = repository.findAll(PageRequest.of(0, 10, Sort.by("id")));
        Page<Book> last = repository.findAll(PageRequest.of(2, 10, Sort.by("id")));

        assertThat(first.getContent()).hasSize(10);
        assertThat(first.getTotalElements()).isEqualTo(25);
        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(first.getContent().get(0).getTitle()).isEqualTo("Книга 1");
        assertThat(last.getContent()).hasSize(5);
        assertThat(last.getContent().get(0).getTitle()).isEqualTo("Книга 21");
        assertThat(last.isLast()).isTrue();
    }

    @Test
    void page_sortsByPriceDesc() {
        givenBook("A", "100.00", 2000, "Роман");
        givenBook("B", "500.00", 2000, "Роман");
        givenBook("C", "300.00", 2000, "Роман");
        givenBook("D", "400.00", 2000, "Роман");
        givenBook("E", "200.00", 2000, "Роман");

        Page<Book> page = repository.findAll(PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "price")));

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent()).extracting(Book::getTitle).containsExactly("B", "D");
    }

    @Test
    void findClassics_readsViewWithBooksBefore1950() {
        givenBook("Інтернат", "350.00", 2017, "Сучасна проза");
        givenBook("Тигролови", "320.00", 1944, "Пригоди");
        givenBook("Кобзар", "250.00", 1840, "Поезія");

        assertThat(repository.findClassics()).extracting(Book::getTitle).containsExactly("Кобзар", "Тигролови");
    }

    @Test
    void countByGenre_callsDatabaseFunction() {
        givenBook("Кобзар", "250.00", 1840, "Поезія");
        givenBook("Маруся Чурай", "210.00", 1979, "поезія");
        givenBook("Тигролови", "320.00", 1944, "Пригоди");

        assertThat(repository.countByGenre("ПОЕЗІЯ")).isEqualTo(2);
        assertThat(repository.countByGenre("Фантастика")).isZero();
    }

    @Test
    void search_findsByWordFromTitleAuthorAndDescription() {
        givenBookWithText("Тигролови", "Іван Багряний", "Пригоди в тайзі");
        givenBookWithText("Інтернат", "Сергій Жадан", "Три дні зими");

        assertThat(repository.search("тигролови")).extracting(Book::getTitle).containsExactly("Тигролови");
        assertThat(repository.search("Жадан")).extracting(Book::getTitle).containsExactly("Інтернат");
        assertThat(repository.search("тайзі")).extracting(Book::getTitle).containsExactly("Тигролови");
    }

    @Test
    void search_findsWholeWordsNotSubstrings() {
        givenBookWithText("Кобзар", "Тарас Шевченко", "Поезії");

        assertThat(repository.search("кобз")).isEmpty();
        assertThat(repository.search("КОБЗАР")).hasSize(1);
    }

    @Test
    void search_severalWordsNarrowResult() {
        givenBookWithText("Море", "Автор", "Книга про синє море");
        givenBookWithText("Море і місто", "Автор", "Книга про місто біля моря");

        assertThat(repository.search("море")).hasSize(2);
        assertThat(repository.search("море місто")).extracting(Book::getTitle).containsExactly("Море і місто");
    }

    @Test
    void search_ranksMoreRelevantBookFirst() {
        givenBookWithText("Подорож", "Автор", "Одного разу згадали дракон");
        givenBookWithText("Дракон", "Автор", "Дракон летить, дракон співає");

        assertThat(repository.search("дракон")).extracting(Book::getTitle).containsExactly("Дракон", "Подорож");
    }

    @Test
    void search_triggerRefreshesVectorOnUpdate() {
        Book book = givenBookWithText("Стара назва", "Автор", "Опис");

        book.setTitle("Нова назва");
        em.flush();

        assertThat(repository.search("нова")).hasSize(1);
        assertThat(repository.search("стара")).isEmpty();
    }
}
