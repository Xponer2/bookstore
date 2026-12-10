# Запуск

```powershell
docker compose up -d                                    # PostgreSQL (5433) і MongoDB (27018)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.10"    # потрібна Java 21
.\mvnw.cmd spring-boot:run                              # Liquibase створить таблицю, VIEW, функцію і стартові книги
```

Або запустіть `BookstoreApplication` в IntelliJ.

# Перед запитами (Windows PowerShell)

- Пишіть `curl.exe`, а не `curl`: у PowerShell 5.1 `curl` це псевдонім `Invoke-WebRequest`, він показує таблицю
  замість JSON і ламає кирилицю у відповіді.
- Щоб кирилиця у відповіді показувалась правильно, один раз на сесію терміналу:

```powershell
[Console]::OutputEncoding = [Text.Encoding]::UTF8
```

- Кирилицю в адресі не пишемо як є: curl не кодує URL, і Tomcat відповідає `400` HTML-сторінкою ще до Spring.
  Параметри з кирилицею передаємо через `-G --data-urlencode "назва=значення"`, curl закодує їх сам.
- Тіла `POST`/`PUT` лежать у файлах `requests/*.json` (`--data-binary @файл`), щоб не екранувати лапки в PowerShell.

# Список книг

```powershell
curl.exe http://localhost:8080/api/books
```

```json
[
  { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
  { "id": 2, "title": "Лісова пісня", "author": "Леся Українка", "price": 180.00, "coverUrl": "/covers/lisova-pisnia.jpg" }
]
```

# Одна книга

```powershell
curl.exe http://localhost:8080/api/books/1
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

```powershell
curl.exe -i http://localhost:8080/api/books/999
```

```
HTTP/1.1 404
Content-Type: application/json

{"status":404,"error":"Not Found","message":"Книгу з id=999 не знайдено","details":[]}
```

# Фільтр за жанром

```powershell
curl.exe -G --data-urlencode "genre=Поезія" http://localhost:8080/api/books
```

```json
[
  { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
  { "id": 10, "title": "Маруся Чурай", "author": "Ліна Костенко", "price": 260.00, "coverUrl": "/covers/marusia-churai.jpg" }
]
```

Регістр не важливий: `genre=поезія` дає те саме.

# Сторінки

`page` з 0, `size` за замовчуванням 10, `sort=поле,asc|desc` (за замовчуванням `id,asc`).

Перша сторінка:

```powershell
curl.exe "http://localhost:8080/api/books/page?page=0&size=3"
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

```powershell
curl.exe "http://localhost:8080/api/books/page?page=1&size=3"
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

```powershell
curl.exe "http://localhost:8080/api/books/page?size=2&sort=price,desc"
```

Неіснуюче поле сортування, 400:

```powershell
curl.exe -i "http://localhost:8080/api/books/page?sort=foo,asc"
```

```json
{"status":400,"error":"Bad Request","message":"Неможливо сортувати за полем 'foo'","details":[]}
```

# Повнотекстовий пошук

Одне слово (шукає в назві, авторі й описі):

```powershell
curl.exe -G --data-urlencode "q=Донбасі" http://localhost:8080/api/books/search
```

```json
[
  { "id": 5, "title": "Інтернат", "author": "Сергій Жадан", "price": 350.00, "coverUrl": "/covers/internat.jpg" },
  { "id": 23, "title": "Доця", "author": "Тамара Горіха Зерня", "price": 360.00, "coverUrl": "/covers/dotsia.jpg" }
]
```

Два слова звужують результат:

```powershell
curl.exe -G --data-urlencode "q=Донбасі 2014" http://localhost:8080/api/books/search
```

```json
[
  { "id": 23, "title": "Доця", "author": "Тамара Горіха Зерня", "price": 360.00, "coverUrl": "/covers/dotsia.jpg" }
]
```

Шматок слова не знаходиться (це не `LIKE`): `q=Кобз` повертає `[]`, а `q=Кобзар` знаходить книгу.

Без `q`, 400:

```json
{"status":400,"error":"Bad Request","message":"Відсутній параметр 'q'","details":[]}
```

# Класика (VIEW classic_books)

```powershell
curl.exe http://localhost:8080/api/books/classics
```

```json
[
  { "id": 1, "title": "Кобзар", "author": "Тарас Шевченко", "price": 250.00, "coverUrl": "/covers/kobzar.jpg" },
  { "id": 20, "title": "Кайдашева сім'я", "author": "Іван Нечуй-Левицький", "price": 170.00, "coverUrl": "/covers/kaidasheva-simia.jpg" }
]
```

# Кількість книг жанру (функція count_books_by_genre)

```powershell
curl.exe -G --data-urlencode "genre=Поезія" http://localhost:8080/api/books/stats
```

```json
{"genre":"Поезія","bookCount":2}
```

# Створити книгу, 201

```powershell
curl.exe -i -X POST http://localhost:8080/api/books -H "Content-Type: application/json" --data-binary "@requests/new-book.json"
```

# Невалідне тіло, 400

```powershell
curl.exe -i -X POST http://localhost:8080/api/books -H "Content-Type: application/json" --data-binary "@requests/invalid-book.json"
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

```powershell
curl.exe -i -X PUT http://localhost:8080/api/books/1 -H "Content-Type: application/json" --data-binary "@requests/update-book.json"
```

# Видалити книгу, 204 (404, якщо такої немає)

Разом з книгою видаляються і її коментарі в MongoDB.

```powershell
curl.exe -i -X DELETE http://localhost:8080/api/books/2
```

# Коментарі (MongoDB)

Додати, 201:

```powershell
curl.exe -i -X POST http://localhost:8080/api/books/1/comments -H "Content-Type: application/json" --data-binary "@requests/new-comment.json"
```

```json
{"id":"6b0fc3db242b25155901ffd0","bookId":1,"author":"Олена","rating":5,"text":"Перечитую кожного року, найкраща збірка.","createdAt":"2026-12-02T07:08:11.955Z","replies":[]}
```

Усі коментарі книги, нові зверху:

```powershell
curl.exe http://localhost:8080/api/books/1/comments
```

Один коментар, змінити, видалити. Спершу збережіть id з відповіді вище у змінну:

```powershell
$id = "6b0fc3db242b25155901ffd0"

curl.exe http://localhost:8080/api/books/1/comments/$id

curl.exe -i -X PUT http://localhost:8080/api/books/1/comments/$id -H "Content-Type: application/json" --data-binary "@requests/update-comment.json"

curl.exe -i -X DELETE http://localhost:8080/api/books/1/comments/$id
```

Коментар до неіснуючої книги, 404:

```powershell
curl.exe -i -X POST http://localhost:8080/api/books/999/comments -H "Content-Type: application/json" --data-binary "@requests/new-comment.json"
```

```json
{"status":404,"error":"Not Found","message":"Книгу з id=999 не знайдено","details":[]}
```

Оцінка поза 1..5 і порожні поля, 400:

```powershell
curl.exe -i -X POST http://localhost:8080/api/books/1/comments -H "Content-Type: application/json" --data-binary "@requests/invalid-comment.json"
```

```json
{"status":400,"error":"Bad Request","message":"Помилка валідації","details":["author: автор обов'язковий","rating: оцінка від 1 до 5","text: текст обов'язковий"]}
```

## Відповіді на коментар (вкладені документи, ПЗ 2.6)

Відповідь не має своєї колекції: вона дописується в масив `replies` усередині документа коментаря, 201.
Відповідь повертає весь коментар:

```powershell
curl.exe -i -X POST http://localhost:8080/api/books/1/comments/$id/replies -H "Content-Type: application/json" --data-binary "@requests/new-reply.json"
```

```json
{"id":"6b194b6d5ffa0c04bd584a18","bookId":1,"author":"Олена","rating":5,"text":"Перечитую кожного року, найкраща збірка.","createdAt":"2026-12-09T12:37:01.051Z","replies":[{"author":"Ігор","text":"Згоден, особливо «Заповіт».","createdAt":"2026-12-09T12:37:01.409073900Z"}]}
```

Коментарі книги, де відповідав певний автор (запит за вкладеним полем `replies.author`):

```powershell
curl.exe -G --data-urlencode "replyAuthor=Ігор" http://localhost:8080/api/books/1/comments
```

Відповідь на неіснуючий коментар, 404:

```powershell
curl.exe -i -X POST http://localhost:8080/api/books/1/comments/000000000000000000000000/replies -H "Content-Type: application/json" --data-binary "@requests/new-reply.json"
```

```json
{"status":404,"error":"Not Found","message":"Коментар з id=000000000000000000000000 не знайдено","details":[]}
```
