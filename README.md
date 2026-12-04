# Order System (Spring Boot + Java 21 + Maven + Flyway + JWT + Docker)

Готовая система управления заказами с регистрацией и авторизацией по JWT, миграциями базы данных Flyway, PostgreSQL и поддержкой Docker.

## Стек технологий
- **Java 21** & **Spring Boot 3.3.5**
- **Maven**
- **Spring Security + JJWT (0.12.6)** — регистрация, вход и защита эндпоинтов Bearer JWT-токеном
- **PostgreSQL 16** + **Spring Data JPA**
- **Flyway** — версионированные SQL-миграции (`V1__create_users.sql`, `V2__create_orders.sql`)
- **Docker & Docker Compose**
- **Swagger UI (OpenAPI)** — интерактивная документация API

---

## Быстрый старт через Docker (рекомендуется)

Запуск приложения и PostgreSQL одной командой:
```bash
docker compose up --build
```

После запуска:
- API доступно по адресу: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Healthcheck: `http://localhost:8080/actuator/health`

Остановка:
```bash
docker compose down
```
*(Чтобы удалить также том с данными БД: `docker compose down -v`)*

---

## Локальный запуск без Docker

1. Поднимите PostgreSQL и создайте базу `orders_db` (или запустите только БД из Docker: `docker compose up -d postgres`).
2. Проверьте параметры подключения в `src/main/resources/application.yaml`.
3. Запустите приложение:
```bash
mvn spring-boot:run
```

## Запуск тестов

Тесты настроены на изолированную in-memory базу H2 (`src/test/resources/application.yaml`), поэтому они не конфликтуют с локальной PostgreSQL и таблицей `flyway_schema_history`:
```bash
mvn test
```

---

## Примеры запросов (API)

### 1. Регистрация пользователя
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "password": "password123"}'
```

### 2. Вход и получение JWT-токена
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "password": "password123"}'
```

### 3. Создание заказа (с токеном)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ВАШ_ТОКЕН>" \
  -d '{
    "items": [
      {"productName": "Ноутбук", "quantity": 1, "unitPrice": 1200.00},
      {"productName": "Мышь", "quantity": 2, "unitPrice": 25.50}
    ]
  }'
```

### 4. Получение списка своих заказов
```bash
curl -X GET http://localhost:8080/api/orders \
  -H "Authorization: Bearer <ВАШ_ТОКЕН>"
```

### 5. Изменение статуса заказа (`NEW`, `PAID`, `SHIPPED`, `DELIVERED`, `CANCELLED`)
```bash
curl -X PATCH http://localhost:8080/api/orders/1/status \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ВАШ_ТОКЕН>" \
  -d '{"status": "PAID"}'
```
