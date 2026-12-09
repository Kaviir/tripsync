# TripSync

Backend REST API for planning trips together: shared itineraries, expense splitting with balances and settlements, document storage, and email invitations with role-based access.

Built with **Java 25, Spring Boot, Spring Security (JWT), Spring Data JPA, MySQL, Flyway and Docker**.

## Features

- **Auth** - register / login with BCrypt-hashed passwords and stateless JWT, brute-force protection on login, change password
- **Trips and members** - create trips, roles `OWNER` / `EDITOR` / `VIEWER` (viewers are read-only)
- **Invitations** - owner invites by email; token is stored only as a SHA-256 hash, expires after 48 h, accept/reject flow, in-app notifications
- **Itinerary** - day-wise itineraries with ordered activities (time, location, estimated cost)
- **Expenses** - record who paid and how it is split between members; split total is validated
- **Balances and settlements** - per-member net balance (`paid - share + settlements sent - settlements received`) and recording of payments between members
- **Documents** - upload tickets/bookings (PDF, images, Word, text) up to 10 MB; file content is verified by its signature, not only by the client-supplied type
- **Admin** - list / update / deactivate / reset password / delete users (`ROLE_ADMIN` only), admin bootstrap on first start
- **Ops** - Flyway migrations, Swagger UI, Actuator health, Docker Compose

## Run with Docker

```bash
git clone <your-repo-url>
cd tripsync
cp .env.example .env
# edit .env: set DB_PASSWORD and JWT_SECRET  (openssl rand -base64 48)
docker compose up --build
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

`RESEND_API_KEY` is optional. If it is empty, invitation emails are not sent and the invitation link is printed in the application log instead.

## Run locally (without Docker for the app)

Requirements: JDK 25, Maven, a running MySQL 8.

```bash
export DB_URL=jdbc:mysql://localhost:3306/tripsync_db
export DB_USERNAME=root
export DB_PASSWORD=your-password
export JWT_SECRET=$(openssl rand -base64 48)
./mvnw spring-boot:run
```

## Tests

```bash
./mvnw test
```

Unit tests cover balance calculation, expense split validation, upload signature checking and login rate limiting.

## API overview

All endpoints except login / register / health / Swagger need `Authorization: Bearer <token>`.

| Area | Endpoint |
|------|----------|
| Auth | `POST /auth/register`, `POST /auth/login`, `PATCH /auth/change-password` |
| Trips | `POST /api/trips`, `GET /api/trips`, `GET/PATCH/DELETE /api/trips/{tripId}` |
| Members | `GET /api/trips/{tripId}/members`, `PATCH /api/trips/{tripId}/members/{userId}/role`, `DELETE /api/trips/{tripId}/members/{userId}` |
| Invitations | `POST /api/trips/{tripId}/invitations`, `POST .../invitations/accept?token=`, `POST .../invitations/reject?token=` |
| Itinerary | `POST/GET /api/trips/{tripId}/itineraries`, `GET/PUT/DELETE .../itineraries/{id}`, `POST/GET .../itineraries/{id}/activities`, `PUT/DELETE .../activities/{activityId}` |
| Expenses | `POST/GET /api/trips/{tripId}/expenses`, `GET /api/trips/{tripId}/balances` |
| Settlements | `POST/GET /api/trips/{tripId}/settlements` |
| Documents | `POST/GET /api/trips/{tripId}/documents`, `GET .../documents/{id}/download`, `DELETE .../documents/{id}` |
| Notifications | `GET /api/notifications`, `PATCH /api/notifications/{id}/read` |
| Admin | `/api/admin/users` (list, get, update, status, reset-password, delete) |

## Configuration

| Variable | Required | Description |
|----------|----------|-------------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | yes | MySQL connection |
| `JWT_SECRET` | yes | Base64, at least 32 bytes |
| `ADMIN_BOOTSTRAP_ENABLED/EMAIL/PASSWORD/FULL_NAME` | no | Creates the first admin on startup |
| `RESEND_API_KEY`, `RESEND_FROM_EMAIL` | no | Sends invitation emails via Resend |
| `APP_BASE_URL` | no | Frontend URL used in invitation links |
| `DOCUMENT_STORAGE_DIR`, `DOCUMENT_MAX_SIZE_BYTES` | no | Where uploads are stored / size limit |
| `SWAGGER_ENABLED` | no | Set `false` in production |

## Project structure

```
com.tripsync
  auth/  user/  trip/  invitation/  itinerary/
  expense/  settlement/  document/  notification/
  config/  common/
```

Each feature package contains its own controller, service, repository, entity and DTOs.

## License

MIT
