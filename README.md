# Bookstore

Книгарня на Spring Boot 3.4 (Java 21). Книги зберігаються в PostgreSQL, коментарі до книг у MongoDB.
Приклади запитів: [requests.md](requests.md).

| пз | виконання |
|---|---|
| pz13 | ✅ |
| pz15 | ✅ |
| pz23 | ✅ |
| pz25 | ✅ |
| pz26 | ✅ |



## Запуск

```bash
docker compose up -d      # PostgreSQL (порт 5433) і MongoDB (порт 27018)
./mvnw spring-boot:run
./mvnw test               # потрібен запущений Docker, тести піднімають свої контейнери
```

Порти 5433 і 27018 замість стандартних, щоб не заважати іншим проєктам з Postgres/Mongo.

## API

| Метод | Шлях | Що робить |
|---|---|---|
| GET | `/api/books?genre=` | усі книги, жанр необов'язковий |
| GET | `/api/books/page?page=&size=&sort=` | сторінка книг, `PageDto` |
| GET | `/api/books/search?q=` | повнотекстовий пошук |
| GET | `/api/books/classics` | книги, видані до 1950 року (VIEW) |
| GET | `/api/books/stats?genre=` | кількість книг жанру (функція в БД) |
| GET | `/api/books/{id}` | одна книга |
| POST | `/api/books` | створити, 201 |
| PUT | `/api/books/{id}` | оновити, 200 / 404 |
| DELETE | `/api/books/{id}` | видалити разом з коментарями, 204 / 404 |
| GET | `/api/books/{id}/comments?replyAuthor=` | коментарі книги, нові зверху; `replyAuthor` залишає ті, де відповідав цей автор |
| GET | `/api/books/{id}/comments/{commentId}` | один коментар |
| POST | `/api/books/{id}/comments` | додати коментар, 201 |
| POST | `/api/books/{id}/comments/{commentId}/replies` | додати відповідь у коментар, 201 / 404 |
| PUT | `/api/books/{id}/comments/{commentId}` | змінити коментар |
| DELETE | `/api/books/{id}/comments/{commentId}` | видалити коментар, 204 |

## Обробка помилок (gz14, ПЗ 1.5)

`GlobalExceptionHandler` (`@RestControllerAdvice`) повертає всі помилки в одному форматі `ErrorResponse`:

```json
{"status":404,"error":"Not Found","message":"Книгу з id=999 не знайдено","details":[]}
```

| Ситуація | Статус |
|---|---|
| книги або коментаря немає (`NotFoundException`) | 404 |
| тіло не пройшло `@Valid`, у `details` список полів | 400 |
| зламаний JSON | 400 |
| нечисловий id (`/api/books/abc`) | 400 |
| сортування за неіснуючим полем (`?sort=foo`) | 400 |
| немає обов'язкового параметра (`/search` без `q`) | 400 |

## Тести

Модульні (без Spring і без БД):

- `BookServiceImplTest`: репозиторій, маппер і репозиторій коментарів підмінені `mock`. Пошук книги
  і 404, фільтр за жанром, сторінка, create без id, update бере id зі шляху і не зберігає неіснуючу,
  delete видаляє й коментарі, класика, статистика, пошук з порожнім запитом не йде в БД.
- `CommentServiceImplTest`: коментар до неіснуючої книги не зберігається, update не змінює `createdAt`,
  відповідь дописується в той самий коментар, відповідь на неіснуючий коментар не зберігається.
- `BookMapperTest`: які поля потрапляють у картку, деталі і в `Book`.

Веб-шар (`@WebMvcTest` + `MockMvc` + `jsonPath`, сервіс через `@MockBean`):

- `BookControllerTest`: усі ендпоінти книг, коди 200/201/204/400/404 і тіло помилки.
- `CommentControllerTest`: 201, 400 на оцінку поза 1..5, 404 для книги і для коментаря, відповідь 201
  і 400 на порожній текст, параметр `replyAuthor` веде на запит за вкладеним полем.

Репозиторій (`@DataJpaTest` проти справжнього `postgres:16-alpine`, докладніше нижче в розділі ПЗ 2.5):

- `BookRepositoryDataJpaTest`: збереження, фільтр за жанром, дві сторінки з 25 книг, сортування,
  видалення, VIEW, функція, пошук за словом (а не шматком слова), кілька слів звужують результат,
  ранжування, тригер оновлює пошуковий вектор.

Mongo-шар (`@DataMongoTest` проти справжнього `mongo:7`, докладніше нижче в розділі ПЗ 2.6):

- `CommentRepositoryDataMongoTest`: рядковий `_id`, коментарі однієї книги від нових до старих, коментар
  не знаходиться через чужу книгу, оновлення документа, `deleteByBookId`, відповіді лежать у тому самому
  документі, пошук за вкладеним полем `replies.author`.

Інтеграційні (`@SpringBootTest`, увесь застосунок, Testcontainers: `postgres:16-alpine` і `mongo:7`):

- `BookstoreApplicationTests`: контекст піднімається, `BookRepository` реалізує JPA-адаптер.
- `LiquibaseMigrationIntegrationTest`: усі changeSet'и застосовані, є VIEW, функція, колонка
  `search_vector`, GIN-індекс і тригер.
- `BookApiIntegrationTest`: дві різні сторінки, сортування, фільтр, пошук через усі шари, CRUD через HTTP.
- `CommentApiIntegrationTest`: CRUD коментарів, 404, 400, коментарі різних книг не змішуються,
  видалення книги видаляє її коментарі з Mongo, відповідь і пошук за її автором через HTTP.

Інтеграційні тести перед кожним тестом очищають `books` (`TRUNCATE ... RESTART IDENTITY`) і колекцію
`comments`, а потім самі створюють потрібні дані. Від стартових даних з міграцій тести не залежать.

Що не покрито і чому:

- `InMemoryBookRepository` і `BookSeeder` (профіль `inmemory`). Це сховище з модуля 1, у звичайному
  запуску воно вимкнене.
- Справжній HTTP-сервер. `MockMvc` викликає контролери без Tomcat, тому порти і CORS не перевіряються.
- Одночасне оновлення однієї книги двома клієнтами. Блокування (`@Version`) поки немає, тож і
  перевіряти нема що.
- Падіння однієї з баз посередині операції, наприклад книга видалилась у Postgres, а Mongo недоступна.
  Спільної транзакції на дві бази немає, такий випадок зараз не обробляється.
- Швидкість пошуку на великій кількості книг. У тестах кілька записів, вплив GIN-індексу там не видно.

## PostgreSQL + JPA (gz21)

`Book` позначена `@Entity` (таблиця `books`, рік у колонці `publish_year`). `JpaBookRepositoryAdapter`
реалізує той самий інтерфейс `BookRepository`, що й старе сховище в пам'яті, тому сервіс і контролер
при переході на Postgres не змінювались. `open-in-view: false`; лінивих колекцій у `Book` немає, тому
`LazyInitializationException` не виникає.

Перевірка, що дані переживають перезапуск:

```bash
curl -X POST localhost:8080/api/books -H "Content-Type: application/json" --data-binary @requests/new-book.json
# зупинити і знову запустити застосунок
docker exec -it bookstore-postgres psql -U bookstore -d bookstore -c "SELECT id, title, price FROM books ORDER BY id DESC LIMIT 3;"
```

## Liquibase і пагінація (gz22, ПЗ 2.3)

Схему створює тільки Liquibase, Hibernate її лише перевіряє (`ddl-auto: validate`).

| changeSet | що робить |
|---|---|
| `001-create-books` | таблиця `books` |
| `002-seed-books` | 20 книг |
| `003-seed-more-books` | ще 3 книги |
| `004-classic-books-view` | VIEW `classic_books` |
| `004-count-books-by-genre-function` | функція `count_books_by_genre` |
| `005-books-full-text-search` | колонка `search_vector`, GIN-індекс, тригер |

На чистій базі (`docker compose down -v`, потім `docker compose up -d`) усе створюється само. При
повторному старті Liquibase бачить записи в `databasechangelog` і нічого не застосовує вдруге:

```bash
docker exec -it bookstore-postgres psql -U bookstore -d bookstore -c "SELECT id, filename FROM databasechangelog ORDER BY orderexecuted;"
```

Пагінація: `GET /api/books/page?page=0&size=3&sort=price,desc`. Репозиторій повертає `Page<Book>`,
сервіс перекладає його у власний `PageDto` (`content`, `page`, `size`, `totalElements`, `totalPages`).
За замовчуванням `size=10`, `sort=id,asc`.

### Що буде, якщо змінити вже застосований changeSet

Я змінив ціну «Кобзаря» у вже застосованому `002-seed-books` з 250.00 на 260.00 і перезапустив
застосунок. Він не стартував:

```
liquibase.ui : ERROR: Exception Primary Class:  ValidationFailedException
  db/changelog/changes/002-seed-books.yaml::002-seed-books::xponer
  was: 9:b47b99bd60fd22f864ef168f059651b3 but is now: 9:e201c2afc249f4b4950ff5d589aab925
```

Для кожного застосованого changeSet'а Liquibase зберігає контрольну суму в `databasechangelog.md5sum`.
На старті він рахує її заново, і якщо вона не збігається, зупиняється: у базі лежить стара версія
зміни, а файл уже інший. Тому застосовані changeSet'и не редагують, а пишуть новий (як `003`).
Після експерименту файл повернув назад.

## VIEW і функція (ПЗ 2.3)

- `classic_books`: книги з `publish_year < 1950`. Читається нативним запитом, ендпоінт `/api/books/classics`.
- `count_books_by_genre(p_genre)`: кількість книг жанру без урахування регістру. Ендпоінт `/api/books/stats?genre=`.

## Повнотекстовий пошук (gz24)

`LIKE '%слово%'` шукає підрядок: не вміє ранжувати, знаходить шматки слів і не використовує звичайний
індекс. Тому в `books` додана колонка `search_vector` типу `tsvector` з назви, автора й опису.
Її заповнює тригер `trg_books_search_vector` при кожному INSERT/UPDATE, а GIN-індекс робить пошук швидким.

```sql
SELECT * FROM books
WHERE search_vector @@ plainto_tsquery('simple', :q)
ORDER BY ts_rank(search_vector, plainto_tsquery('simple', :q)) DESC, id
```

`plainto_tsquery` перетворює текст запиту на слова, з'єднані через AND, тому кожне нове слово звужує
результат. `ts_rank` ставить вище книги, де слово трапляється частіше. Конфігурація `'simple'`, бо
вбудованої української в PostgreSQL немає: слова тільки переводяться в нижній регістр, без
зведення до основи, тому «Донбасі» і «Донбас» для пошуку різні слова.

Запит проходить через усі шари: `BookController` → `BookService` → `BookRepository` → `BookJpaRepository`.
Колонки `search_vector` у сутності немає, вона потрібна тільки базі.

## Тести репозиторію і N+1 (ПЗ 2.5)

Пагінація, сортування, фільтр за жанром і повнотекстовий пошук описані вище. Тут про тести
репозиторію і проблему N+1.

### `@DataJpaTest`

`BookRepositoryDataJpaTest` перевіряє запити до бази, не піднімаючи весь застосунок:

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import(JpaBookRepositoryAdapter.class)
class BookRepositoryDataJpaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");
```

- `@DataJpaTest` піднімає тільки JPA-частину: `DataSource`, Hibernate, Liquibase, сутності і
  Spring Data-репозиторії. Контролерів, сервісів і Mongo в цьому тесті немає, тому він швидший.
- За замовчуванням `@DataJpaTest` підміняє базу на вбудовану в пам'ять (наприклад, H2). Нам це не підходить:
  VIEW, функція, `tsvector`, GIN і тригер є тільки в PostgreSQL. `replace = NONE` вимикає підміну,
  і тест працює з Postgres у контейнері. `@ServiceConnection` сам передає Spring адресу контейнера.
- `JpaBookRepositoryAdapter` позначений просто `@Repository`, це не Spring Data-інтерфейс, тому
  `@DataJpaTest` сам його не створює. Його підключає `@Import`, і тест іде через наш інтерфейс
  `BookRepository`: адаптер → `BookJpaRepository` → Postgres.
- Схему створює Liquibase, як і в звичайному запуску (`ddl-auto: validate`).

Тест автономний. Кожен тест `@DataJpaTest` іде в транзакції, яку Spring наприкінці відкочує. На
початку тесту `DELETE FROM Book` прибирає стартові книги з міграцій, тест сам додає свої книги і
перевіряє тільки їх. Після відкату база знову така, як після міграцій, тож тести не впливають один
на одного. Конкретних `id` тести не чекають.

`TestEntityManager.flush()` у тестах відправляє INSERT/UPDATE у базу одразу. Так тригер точно
перерахує `search_vector` до пошуку, і тест не залежить від того, коли Hibernate сам вирішить
записати зміни.

### N+1

N+1 виникає, коли в сутності є лінивий зв'язок (наприклад, `@ManyToOne Author author`). Один
запит дістає список книг, а потім маппер для кожної книги читає `book.getAuthor().getName()`, і
Hibernate робить ще по одному `SELECT ... FROM authors WHERE id = ?`. Для сторінки з 20 книг
виходить 1 + 20 запитів.

У нас N+1 немає: `Book` не має зв'язків з іншими сутностями, автор зберігається рядком у колонці
`author`, а коментарі лежать у MongoDB і читаються окремим запитом тільки для однієї книги. Це видно
в лозі SQL (`@DataJpaTest` вмикає `show-sql`). На сторінку йде два запити, хоч би скільки книг було
на сторінці:

```
select b1_0.id,b1_0.author,...,b1_0.publish_year from books b1_0 order by b1_0.id offset ? rows fetch first ? rows only
select count(b1_0.id) from books b1_0
```

Другий запит рахує `totalElements` для `Page`.

Якби автор став окремою сутністю, N+1 прибирався б так: зв'язок завантажується одним запитом з
`JOIN` разом зі списком.

```java
@EntityGraph(attributePaths = {"author"})
Page<Book> findAll(Pageable pageable);
```

Або те саме явно в JPQL: `SELECT b FROM Book b JOIN FETCH b.author`.

## Коментарі в MongoDB (gz24, ПЗ 2.6)

Коментарі лежать у колекції `comments` (`@Document`, `MongoRepository`).

Чому в Mongo, а не в Postgres:

- коментар завжди читається разом з книгою і ніколи не з'єднується з іншими таблицями, JOIN не потрібен;
- коментарів може бути набагато більше, ніж книг, і вони тільки додаються, документна база з цим легко справляється;
- структура може змінюватись (фото, відповіді, лайки), а в Mongo для цього не треба писати міграцію;
- для книг важливі цілісність і точні запити (ціни, пошук, звіти), тому книги лишаються в Postgres.

Зовнішнього ключа між базами немає, тому узгодженість тримає код:

- перед будь-якою дією з коментарем `CommentServiceImpl` перевіряє, що книга є в Postgres, інакше 404;
- коментар шукається за парою `id` + `bookId`, тому через чужу книгу його не прочитати;
- `BookServiceImpl.delete` після видалення книги видаляє і всі її коментарі (`deleteByBookId`).

### Що де лежить

- MongoDB у Docker: `docker-compose.yml`, сервіс `mongo` (`mongo:7`, порт 27018). Залежність
  `spring-boot-starter-data-mongodb` у `pom.xml`, адреса в `application.yaml` (`spring.data.mongodb.uri`).
- Документ: `domain/Comment.java`, `@Document("comments")`, `@Id String id` (це `_id` документа), `bookId`
  як звичайне поле-зв'язок, не зовнішній ключ.
- Репозиторій: `repository/mongo/CommentRepository.java`, `MongoRepository<Comment, String>` дає CRUD, а
  похідні методи будують запит з назви: `findByBookIdOrderByCreatedAtDescIdDesc`, `findByIdAndBookId`,
  `deleteByBookId`, `findByBookIdAndRepliesAuthorOrderByCreatedAtDescIdDesc`.
- Сервіс і контролер: `CommentServiceImpl`, `CommentController` (`/api/books/{bookId}/comments`). Назовні
  йдуть `CommentDto` і `ReplyDto`, вхідні дані перевіряє `@Valid`.

### Вкладені документи

Відповіді на коментар (`domain/Reply.java`) не мають своєї колекції: вони лежать масивом `replies`
усередині документа коментаря. Коментар з усіма відповідями читається одним запитом, без окремої таблиці
і без JOIN. У Postgres для цього довелося б заводити таблицю `replies` із зовнішнім ключем і міграцію.

Запит за вкладеним полем: похідний метод `findByBookIdAndRepliesAuthor...` Spring Data перетворює на
`{ bookId: 1, "replies.author": "Ігор" }`. Mongo сам заходить у масив і знаходить коментар, якщо автор є
хоча б в одній відповіді. Через HTTP: `GET /api/books/1/comments?replyAuthor=Ігор`.

Старі коментарі, збережені до появи `replies`, не потребують міграції: поля в документі немає, і
`Comment` отримує порожній список.

### Тести Mongo-шару

- `CommentRepositoryDataMongoTest`: `@DataMongoTest` піднімає тільки Mongo-частину (MongoTemplate,
  Mongo-репозиторії), без Postgres, сервісів і контролерів. Контейнер `MongoDBContainer("mongo:7")` з
  `@Container @ServiceConnection`: Spring Boot сам підставляє адресу контейнера.
- `CommentApiIntegrationTest`: увесь застосунок з обома контейнерами (`TestcontainersConfiguration`),
  перевіряє 404 для неіснуючої книги, тобто узгодженість двох сховищ.
- Обидва тести автономні: `@BeforeEach` чистить колекцію (а інтеграційний ще й таблицю `books`), кожен тест
  сам створює свої документи. Порядок методів випадковий (`@TestMethodOrder(MethodOrderer.Random.class)`),
  тож залежність тестів один від одного одразу б проявилась.

## Транзакції

`BookServiceImpl` позначено `@Transactional(readOnly = true)` на рівні класу: методи читання не роблять flush
і dirty checking. Методи, що змінюють дані (`create`, `update`, `delete`), мають власний `@Transactional`,
і він перекриває класовий.

`delete` робить дві дії: видаляє книгу в Postgres і її коментарі в Mongo. Якщо видалення коментарів
кидає виняток, транзакція Postgres відкочується, і книга лишається. Без `@Transactional` видалення книги
закомітилось би одразу, а коментарі лишились би «сиротами». Mongo ця транзакція не охоплює: якщо коментарі
вже видалено, а коміт Postgres не пройде, їх не повернути. Для повної гарантії потрібен outbox (заняття 3.2).

Відкат перевіряє `BookServiceTransactionIntegrationTest`: репозиторій коментарів підмінено `@MockBean`, який
кидає виняток, і після `delete` книга все ще є в Postgres.
