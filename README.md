# Парсер цен на товары

Многопоточное Spring Boot приложение для автоматизированного сбора, обработки и хранения данных о товарах из веб-источников.

## Описание

Приложение парсит информацию о товарах (заголовок, описание, цена, дата публикации) с веб-источников, в частности с учебного сайта [Books to Scrape](https://books.toscrape.com/), и сохраняет данные в базу данных H2. Поддерживает автоматический запуск по расписанию и REST API для управления парсингом.

## Технологии

- **Spring Boot 3.2.0**
- **Spring Data JPA** - для работы с базой данных
- **H2 Database** - встроенная база данных
- **Spring WebFlux** - для асинхронных HTTP запросов
- **Jsoup** - для парсинга HTML
- **Lombok** - для упрощения кода
- **Maven** - система сборки

## Требования

- Java JDK 17 или выше
- Maven 3.6+

## Установка и запуск

### 1. Клонирование репозитория

```bash
git clone <url-репозитория>
cd "Теория и практика многопоточности"
```

### 2. Сборка проекта

```bash
mvn clean install
```

### 3. Запуск приложения

```bash
mvn spring-boot:run
```

Или через IDE (IntelliJ IDEA):
- Открыть проект
- Найти класс `ParserApplication.java`
- Запустить метод `main()`

Приложение запустится на порту **8080**.

## Использование API

### 1. Добавление URL товара в очередь парсинга

**POST** `http://localhost:8080/api/parse`

**Content-Type:** `application/json`

**Тело запроса:**
```json
{
  "url": "https://books.toscrape.com/catalogue/a-light-in-the-attic_1000/index.html"
}
```

**Пример с curl:**
```bash
curl -X POST http://localhost:8080/api/parse -H "Content-Type: application/json" -d '{"url": "https://books.toscrape.com/catalogue/a-light-in-the-attic_1000/index.html}'
```

**Ответ:**
```
URL добавлен в очередь парсинга: https://books.toscrape.com/catalogue/a-light-in-the-attic_1000/index.html
```

### 2. Получение результатов парсинга

**GET** `http://localhost:8080/answer`

**Параметры запроса:**
- `page` (опционально, по умолчанию 0) - номер страницы
- `size` (опционально, по умолчанию 10) - размер страницы
- `sortBy` (опционально) - поле для сортировки (price, title, createdAt)
- `sortDir` (опционально, по умолчанию asc) - направление сортировки (asc, desc)

**Примеры запросов:**

```bash
# Получить первую страницу (10 товаров)
curl http://localhost:8080/answer

# Получить вторую страницу с 20 товарами
curl "http://localhost:8080/answer?page=1&size=20"

# Сортировка по цене по возрастанию
curl "http://localhost:8080/answer?sortBy=price&sortDir=asc"

# Сортировка по дате создания по убыванию
curl "http://localhost:8080/answer?sortBy=createdAt&sortDir=desc"
```

**Пример ответа:**
```json
{
  "content": [
    {
      "id": 1,
      "title": "A Light in the Attic",
      "description": "Описание книги...",
      "price": 51.77,
      "url": "https://books.toscrape.com/catalogue/a-light-in-the-attic_1000/index.html",
      "publicationDate": "2024-01-15T10:30:00",
      "createdAt": "2024-01-15T12:00:00",
      "source": "booksToScrape"
    }
  ],
  "totalElements": 25,
  "totalPages": 3,
  "currentPage": 0,
  "pageSize": 10
}
```

### 3. Проверка статуса парсинга

**GET** `http://localhost:8080/api/parse/status`

**Ответ:**
```json
{
  "queueSize": 5,
  "activeTasks": 2,
  "status": "В процессе"
}
```

### 4. Ручной запуск обработки очереди

**POST** `http://localhost:8080/api/parse/process`

Запускает обработку всех URL из очереди немедленно.

## Автоматический парсинг

Приложение автоматически запускает парсинг всех URL из очереди **каждый час** (3600000 миллисекунд).

Настройки расписания можно изменить в `application.properties`:
```properties
parser.schedule.enabled=true
parser.schedule.initial-delay=60000  # Задержка перед первым запуском (1 минута)
parser.schedule.fixed-rate=3600000   # Интервал между запусками (1 час)
```

## Просмотр базы данных

H2 Console доступен по адресу: `http://localhost:8080/h2-console`

**Параметры подключения:**
- JDBC URL: `jdbc:h2:mem:productdb`
- Username: `sa`
- Password: (пусто)

## Особенности реализации

### Многопоточность

- **Кастомный ExecutorService**: ThreadPoolExecutor с настраиваемым количеством потоков (5-10 потоков)
- **Потокобезопасные структуры данных**: 
  - `ConcurrentHashMap` для кэша обработанных URL
  - `BlockingQueue` для очереди задач
  - `AtomicInteger` для счетчика активных задач
- **parallelStreamApi**: используется для сортировки и фильтрации результатов из БД

### Парсинг

- **WebFlux WebClient**: для асинхронных HTTP запросов
- **Jsoup**: для парсинга HTML
- Поддержка Books to Scrape, Ozon и универсальный парсер для других сайтов

### База данных

- **H2 in-memory**: база данных запускается автоматически при старте приложения
- Данные сохраняются в памяти и теряются при перезапуске приложения

## Структура проекта

```
src/main/java/com/parser/
├── ParserApplication.java          # Главный класс приложения
├── config/
│   ├── ExecutorConfig.java         # Конфигурация ExecutorService
│   └── WebClientConfig.java        # Конфигурация WebClient
├── controller/
│   ├── ParserController.java       # Управление парсингом
│   └── ResultController.java       # Получение результатов (/answer)
├── model/
│   └── Product.java                # Сущность товара
├── repository/
│   └── ProductRepository.java      # JPA репозиторий
├── service/
│   ├── ParserService.java          # Основная логика парсинга
│   ├── WebParserService.java       # Парсинг HTML
│   └── SchedulerService.java       # Автоматический запуск
└── dto/
    ├── ParseRequest.java           # DTO для запроса
    └── ProductResponse.java        # DTO для ответа
```

## Примеры использования для проверки

### Шаг 1: Запустить приложение
```bash
mvn spring-boot:run
```

### Шаг 2: Добавить URL товара (страница книги на Books to Scrape)
```bash
curl -X POST http://localhost:8080/api/parse \
  -H "Content-Type: application/json" \
  -d '{"url": "https://books.toscrape.com/catalogue/a-light-in-the-attic_1000/index.html"}'
```

### Шаг 3: Запустить обработку очереди (опционально, иначе будет автоматически через час)
```bash
curl -X POST http://localhost:8080/api/parse/process
```

### Шаг 4: Получить результаты
```bash
curl "http://localhost:8080/answer?page=0&size=10&sortBy=price&sortDir=asc"
```

## Примечания

- Приложение использует in-memory базу данных H2, поэтому данные не сохраняются между перезапусками
- Для продакшена рекомендуется использовать PostgreSQL или MySQL
- Парсинг может не работать для всех URL, так как структура HTML сайтов может изменяться
- Рекомендуется добавлять задержки между запросами для избежания блокировок