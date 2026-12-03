# Запуск

```bash
docker compose up -d          # PostgreSQL (5433) і MongoDB (27018)
./mvnw spring-boot:run        # Liquibase створить таблицю, VIEW, функцію і стартові книги
```

У Windows PowerShell пишіть `curl.exe`. JSON передається з файлів у папці `requests`, а кирилицю в
адресі краще передавати закодованою (або відкрити адресу в браузері).

# Список книг

```bash
curl http://localhost:8080/api/books
```

```json
[
  { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
  { "id": 2, "title": "Лісова пісня", "author": "Леся Українка", "price": 180.00, "coverUrl": "/covers/lisova-pisnia.jpg" }
]
```

# Одна книга

```bash
curl http://localhost:8080/api/books/1
```

```json
{
  "id": 1,
  "title": "Кобзар",
  "author": "Тарас Шевченко",
  "price": 250.00,
  "year": 1840,
  "coverUrl": "/covers/kobzar.jpg",
  "description": "Перша збірка поетичних творів Шевченка.",
  "genre": "Поезія"
}
```

# 404

```bash
curl -i http://localhost:8080/api/books/999
```

```
HTTP/1.1 404
Content-Type: application/json

{"status":404,"error":"Not Found","message":"Книгу з id=999 не знайдено","details":[]}
```

# Фільтр за жанром

```bash
curl "http://localhost:8080/api/books?genre=Поезія"
# закодовано:
curl "http://localhost:8080/api/books?genre=%D0%9F%D0%BE%D0%B5%D0%B7%D1%96%D1%8F"
```

```json
[
  { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
  { "id": 10, "title": "Маруся Чурай", "author": "Ліна Костенко", "price": 260.00, "coverUrl": "/covers/marusia-churai.jpg" }
]
```

Регістр не важливий: `?genre=поезія` дає те саме.

# Сторінки

`page` з 0, `size` за замовчуванням 10, `sort=поле,asc|desc` (за замовчуванням `id,asc`).

Перша сторінка:

```bash
curl "http://localhost:8080/api/books/page?page=0&size=3"
```

```json
{
  "content": [
    { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
    { "id": 2, "title": "Лісова пісня", "author": "Леся Українка", "price": 180.00, "coverUrl": "/covers/lisova-pisnia.jpg" },
    { "id": 3, "title": "Захар Беркут", "author": "Іван Франко", "price": 210.00, "coverUrl": "/covers/zakhar-berkut.jpg" }
  ],
  "page": 0,
  "size": 3,
  "totalElements": 24,
  "totalPages": 8
}
```

Друга сторінка:

```bash
curl "http://localhost:8080/api/books/page?page=1&size=3"
```

```json
{
  "content": [
    { "id": 4, "title": "Тигролови", "author": "Іван Багряний", "price": 320.00, "coverUrl": "/covers/tyhrolovy.jpg" },
    { "id": 5, "title": "Інтернат", "author": "Сергій Жадан", "price": 350.00, "coverUrl": "/covers/internat.jpg" },
    { "id": 6, "title": "Тіні забутих предків", "author": "Михайло Коцюбинський", "price": 190.00, "coverUrl": "/covers/tini.jpg" }
  ],
  "page": 1,
  "size": 3,
  "totalElements": 24,
  "totalPages": 8
}
```

З сортуванням за ціною:

```bash
curl "http://localhost:8080/api/books/page?size=2&sort=price,desc"
```

Неіснуюче поле сортування, 400:

```bash
curl -i "http://localhost:8080/api/books/page?sort=foo,asc"
```

```json
{"status":400,"error":"Bad Request","message":"Неможливо сортувати за полем 'foo'","details":[]}
```

# Повнотекстовий пошук

Одне слово (шукає в назві, авторі й описі):

```bash
curl "http://localhost:8080/api/books/search?q=Донбасі"
# закодовано:
curl "http://localhost:8080/api/books/search?q=%D0%94%D0%BE%D0%BD%D0%B1%D0%B0%D1%81%D1%96"
```

```json
[
  { "id": 5, "title": "Інтернат", "author": "Сергій Жадан", "price": 350.00, "coverUrl": "/covers/internat.jpg" },
  { "id": 23, "title": "Доця", "author": "Тамара Горіха Зерня", "price": 360.00, "coverUrl": "/covers/dotsia.jpg" }
]
```

Два слова звужують результат:

```bash
curl "http://localhost:8080/api/books/search?q=Донбасі 2014"
# закодовано:
curl "http://localhost:8080/api/books/search?q=%D0%94%D0%BE%D0%BD%D0%B1%D0%B0%D1%81%D1%96%202014"
```

```json
[
  { "id": 23, "title": "Доця", "author": "Тамара Горіха Зерня", "price": 360.00, "coverUrl": "/covers/dotsia.jpg" }
]
```

Шматок слова не знаходиться (це не `LIKE`): `?q=Кобз` повертає `[]`, а `?q=Кобзар` знаходить книгу.

Без `q`, 400:

```json
{"status":400,"error":"Bad Request","message":"Відсутній параметр 'q'","details":[]}
```

# Класика (VIEW classic_books)

```bash
curl http://localhost:8080/api/books/classics
```

```json
[
  { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
  { "id": 20, "title": "Кайдашева сім'я", "author": "Іван Нечуй-Левицький", "price": 170.00, "coverUrl": "/covers/kaidasheva-simia.jpg" }
]
```

# Кількість книг жанру (функція count_books_by_genre)

```bash
curl "http://localhost:8080/api/books/stats?genre=Поезія"
```

```json
{"genre":"Поезія","bookCount":2}
```

# Створити книгу, 201

```bash
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  --data-binary @requests/new-book.json
```

# Невалідне тіло, 400

```bash
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  --data-binary @requests/invalid-book.json
```

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Помилка валідації",
  "details": ["author: автор обов'язковий", "price: ціна має бути додатною", "title: назва обов'язкова"]
}
```

# Оновити книгу, 200 (404, якщо такої немає)

```bash
curl -i -X PUT http://localhost:8080/api/books/1 \
  -H "Content-Type: application/json" \
  --data-binary @requests/update-book.json
```

# Видалити книгу, 204 (404, якщо такої немає)

Разом з книгою видаляються і її коментарі в MongoDB.

```bash
curl -i -X DELETE http://localhost:8080/api/books/2
```

# Коментарі (MongoDB)

Додати, 201:

```bash
curl -i -X POST http://localhost:8080/api/books/1/comments \
  -H "Content-Type: application/json" \
  --data-binary @requests/new-comment.json
```

```json
{"id":"6b0fc3db242b25155901ffd0","bookId":1,"author":"Олена","rating":5,"text":"Перечитую кожного року, найкраща збірка.","createdAt":"2026-12-02T07:08:11.955Z"}
```

Усі коментарі книги, нові зверху:

```bash
curl http://localhost:8080/api/books/1/comments
```

Один коментар, змінити, видалити (замість `<id>` підставте id з відповіді вище):

```bash
curl http://localhost:8080/api/books/1/comments/<id>

curl -i -X PUT http://localhost:8080/api/books/1/comments/<id> \
  -H "Content-Type: application/json" \
  --data-binary @requests/update-comment.json

curl -i -X DELETE http://localhost:8080/api/books/1/comments/<id>
```

Коментар до неіснуючої книги, 404:

```bash
curl -i -X POST http://localhost:8080/api/books/999/comments \
  -H "Content-Type: application/json" \
  --data-binary @requests/new-comment.json
```

```json
{"status":404,"error":"Not Found","message":"Книгу з id=999 не знайдено","details":[]}
```

Оцінка поза 1..5 і порожні поля, 400:

```json
{"status":400,"error":"Bad Request","message":"Помилка валідації","details":["author: автор обов'язковий","rating: оцінка від 1 до 5","text: текст обов'язковий"]}
```
