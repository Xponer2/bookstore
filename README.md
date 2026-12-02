# Bookstore

Книгарня на Spring Boot 3.4 (Java 21). Книги зберігаються в PostgreSQL, коментарі до книг у MongoDB.
Приклади запитів: [requests.md](requests.md).

| пз | виконання |
|---|---|
| pz13 | ✅ |
| pz15 | ✅ |
| pz23 | ✅ |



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
| GET | `/api/books/{id}/comments` | коментарі книги, нові зверху |
| GET | `/api/books/{id}/comments/{commentId}` | один коментар |
| POST | `/api/books/{id}/comments` | додати коментар, 201 |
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
- `CommentServiceImplTest`: коментар до неіснуючої книги не зберігається, update не змінює `createdAt`.
- `BookMapperTest`: які поля потрапляють у картку, деталі і в `Book`.

Веб-шар (`@WebMvcTest` + `MockMvc` + `jsonPath`, сервіс через `@MockBean`):

- `BookControllerTest`: усі ендпоінти книг, коди 200/201/204/400/404 і тіло помилки.
- `CommentControllerTest`: 201, 400 на оцінку поза 1..5, 404 для книги і для коментаря.

Інтеграційні (Testcontainers: `postgres:16-alpine` і `mongo:7`):

- `LiquibaseMigrationIntegrationTest`: усі changeSet'и застосовані, є VIEW, функція, колонка
  `search_vector`, GIN-індекс і тригер.
- `BookRepositoryIntegrationTest`: збереження, фільтр, сторінка з сортуванням, VIEW, функція.
- `BookFullTextSearchIntegrationTest`: пошук за словом, кілька слів звужують результат, ранжування,
  тригер оновлює пошуковий вектор, ендпоінт `/search`.
- `BookApiIntegrationTest`: дві різні сторінки, сортування, CRUD через HTTP.
- `CommentApiIntegrationTest`: CRUD коментарів, 404, 400, коментарі різних книг не змішуються,
  видалення книги видаляє її коментарі з Mongo.

Кожен інтеграційний тест перед запуском очищає `books` (`TRUNCATE ... RESTART IDENTITY`) і колекцію
`comments`, а потім сам створює потрібні дані. Від стартових даних з міграцій тести не залежать.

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

## Коментарі в MongoDB (gz24)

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
