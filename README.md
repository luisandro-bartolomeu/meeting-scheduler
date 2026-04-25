# Meeting Scheduler

REST API for scheduling meetings with room management, token authentication, idempotent writes, rate limiting and documented endpoints.

## What this project delivers

- User registration and login with opaque bearer tokens
- Bootstrap admin account for initial setup
- Room creation and discovery
- Meeting creation, update, cancellation and filtered listing
- Conflict detection for rooms, organizers and participants
- Idempotency on write endpoints through `Idempotency-Key`
- Rate limiting on selected endpoints through the existing aspect-based approach
- Fetch-join based meeting reads to avoid `N+1`
- OpenAPI documentation for GitHub and Swagger UI

## Architecture

This codebase keeps the structure of the original project and extends it coherently:

- `Controller`: REST endpoints
- `Service`: application rules and orchestration
- `Repositories`: JPA queries and fetch optimization
- `Models`: entities and enums
- `annotation` + `aspect`: rate limiting and idempotency cross-cutting concerns
- `config`: security, OpenAPI and bootstrap setup
- `dto`: request and response contracts
- `exception`: API error handling

## Domain model

- `users`: user accounts and roles
- `rooms`: meeting rooms
- `meetings`: scheduled meetings
- `meeting_participants`: attendees linked to meetings
- `auth_tokens`: server-side stored bearer tokens
- `idempotency_records`: replay-safe write responses

## Running locally

### Database

Default PostgreSQL configuration:

- Database: `meeting_scheduler`
- User: `meeting_scheduler`
- Password: `meeting_scheduler`

Override if needed:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/meeting_scheduler"
$env:DB_USERNAME="meeting_scheduler"
$env:DB_PASSWORD="meeting_scheduler"
```

### Admin bootstrap

On first boot the app creates:

- Email: `admin@meetings.local`
- Password: `ChangeMe123!`

Override or disable:

```powershell
$env:BOOTSTRAP_ADMIN_EMAIL="admin@example.com"
$env:BOOTSTRAP_ADMIN_PASSWORD="StrongPassword123!"
$env:BOOTSTRAP_ADMIN_ENABLED="true"
```

### Start the app

```powershell
$env:MAVEN_USER_HOME="$PWD/.m2"
.\mvnw.cmd spring-boot:run
```

## API docs

- Swagger UI: `http://localhost:8080/docs`
- OpenAPI JSON: `http://localhost:8080/api-docs`

## Authentication

1. `POST /api/auth/register` or `POST /api/auth/login`
2. Read `accessToken`
3. Send `Authorization: Bearer <token>`

Example:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@meetings.local","password":"ChangeMe123!"}'
```

## Idempotency

Write endpoints support the `Idempotency-Key` header.

- First request is executed normally
- Repeated request with the same actor, route, method and body returns the cached result
- Reusing the same key with a different payload returns `409 Conflict`

## Rate limiting

Rate limiting stays aligned with the original aspect-based idea.

- Auth endpoints are explicitly limited
- Read endpoints can be limited with `@RateLimit`
- Exceeded requests return `429 Too Many Requests`

## Main endpoints

### Authentication

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`

### Rooms

- `POST /api/rooms` (`ADMIN`)
- `GET /api/rooms`
- `GET /api/rooms/{id}`
- `GET /api/rooms/available`

### Meetings

- `POST /api/bookings`
- `GET /api/bookings?from=&to=`
- `GET /api/bookings/{id}`
- `PUT /api/bookings/{id}`
- `POST /api/bookings/{id}/cancel`

## Example payloads

### Create room

```json
{
  "name": "Atlas West",
  "location": "Floor 4",
  "capacity": 10,
  "resources": "TV, Whiteboard"
}
```

### Create meeting

```json
{
  "title": "Quarterly planning",
  "description": "Q3 roadmap review",
  "roomId": 1,
  "startTime": "2026-05-02T14:00:00Z",
  "endTime": "2026-05-02T15:30:00Z",
  "participantIds": [2, 3, 4]
}
```

## Notes for GitHub reviewers

- Schema versioning lives in `src/main/resources/db/migration`
- Security is stateless and token-based
- Meeting reads load organizer, room and participants without lazy query cascades
- Tests cover full booking flow and auth endpoint rate limiting
