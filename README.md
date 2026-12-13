# Orderly

Java 21, Spring Boot, PostgreSQL, JWT, HTML, CSS and JavaScript.

## Run (PowerShell)

Set an administrator password before starting the application for the first time:

```powershell
$env:APP_ADMIN_USERNAME = "admin"
$env:APP_ADMIN_PASSWORD = "YourStrongPassword123!"
docker compose up --build
```

Open http://localhost:8080. The administrator is created only if the password is supplied. The password is stored as a BCrypt hash. Existing administrators are not overwritten on restart. If the chosen username already belongs to a regular user, choose another administrator username. Public registration always creates ROLE_USER. Registration requires `username`, `password`, and `confirmPassword` (matching the password). Missing or mismatched confirmation returns HTTP 400. Confirmation is not stored.

## Permissions

| API | USER | ADMIN |
|---|---|---|
| POST /api/orders | Yes | Yes |
| GET /api/orders | No | Yes |
| GET /api/orders/{id} | No | Yes |
| PUT /api/orders/{id} | No | Yes |
| PATCH /api/orders/{id}/status | No | Yes |
| DELETE /api/orders/{id} | No | Yes |

Administrators manage orders from all users. Users can only create orders. Existing status transition rules are preserved. All order endpoints require JWT authentication and enforce roles on the server.

Swagger: http://localhost:8080/swagger-ui.html

Tests: `mvn test` (Java 21 and Maven required).
