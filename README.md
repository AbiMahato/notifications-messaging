# Notification & Messaging System (Spring Boot + STOMP)

This project provides a backend reference for user notifications and messaging with real‑time delivery over WebSockets (STOMP) and durable persistence via JPA/Hibernate. It includes a normalized notification data model (template + per‑user status), a simple messaging service with typing indicators, and local test pages.

## Features

- **Notifications**
  - Normalized model: `NotificationTemplate` (content) + `UserNotification` (per‑user status)
  - Bulk creation with chunked `saveAll` and JPA batching
  - Async fan‑out of new notifications via STOMP `/topic/notifications/{userId}`
  - REST: list/paginate, unread count, mark‑as‑read, mark‑all‑as‑read
- **Messaging**
  - Persisted user‑to‑user messages
  - Real‑time delivery to both sender and receiver on `/topic/messages/{userId}`
  - Typing indicators via `/app/typing` → `/topic/typing/{receiverId}`
- **Tooling**
  - H2 in‑memory DB (dev), JPA/Hibernate with JDBC batching enabled
  - MapStruct for DTO mapping
  - Web test pages: `message-client.html`, `notification-client.html`

## Tech Stack

- Java 17, Spring Boot 3.x
- Spring Web, Spring WebSocket (STOMP), Spring Data JPA
- H2 (dev), MapStruct (DTO mapping), Lombok

## Getting Started

### Prerequisites

- JDK 17+
- Git, Internet access for dependencies

### Run locally (Gradle)

```bash
# from repo root
./gradlew clean bootRun
# app starts on http://localhost:8080
```

Open local test pages:

- Notifications UI: http://localhost:8080/notification-client.html
- Messaging UI (two‑pane simplified version available earlier; final single‑pane): http://localhost:8080/message-client.html

H2 console (dev):

- http://localhost:8080/h2-console  
  JDBC URL: `jdbc:h2:mem:notificationdb`, user: `sa`, password: (empty)

## Docker

Build the image:

```bash
docker build -t notifications-messaging:latest .
```

Run the container:

```bash
docker run --rm -p 8080:8080 --name notifications-messaging notifications-messaging:latest
# App available at http://localhost:8080
```

Optional JVM options:

```bash
docker run --rm -p 8080:8080 -e JAVA_OPTS="-Xms256m -Xmx512m" notifications-messaging:latest
```

## Configuration

`src/main/resources/application.properties` (excerpt):

```properties
server.port=8080
spring.datasource.url=jdbc:h2:mem:notificationdb
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.jdbc.batch_size=500
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

> For production, switch to Postgres/MySQL and consider UUID/BINARY(16) or SEQUENCE IDs to keep insert batching effective. Add proper indexes and restrict WebSocket origins.

## REST Endpoints (Current Demo)

### Notifications (`/api/notifications`)

- `POST /api/notifications`  
  Create a template + bulk per‑user notifications from `NotificationRequest { userIds[], title, message, type }`. Returns first `NotificationResponse`.

- `GET /api/notifications/user/{userId}`  
  List a user’s notifications (ordered by `createdAt` desc).  
  > In production, add pagination `?page=&size=`.

- `GET /api/notifications/user/{userId}/unread-count`  
  Returns `{ "unreadCount": number }`.

- `PUT /api/notifications/{id}/read`  
  Mark one notification as read; pushes an update event.

- `PUT /api/notifications/user/{userId}/read-all`  
  Mark all of a user’s notifications as read.

### Messaging (`/api/messages`)

- `POST /api/messages`  
  Body: `MessageRequest { senderId, receiverId, content }` → `MessageResponse`

- `GET /api/messages/​conversation?userA=...&userB=...`  
  Get conversation ordered by time (consider `page/size` for prod).

## WebSocket (STOMP)

**Endpoint**

- `/ws` (see `WebSocketConfig`)

**Topics**

- Notifications:
  - `/topic/notifications/{userId}` — new notification payloads (NotificationResponse)
  - (optional) `/topic/notifications/unread-count/{userId}` — unread count changes
- Messaging:
  - `/topic/messages/{userId}` — new messages
  - `/topic/typing/{userId}` — typing indicators

**App destination**

- Typing forwarder: `@MessageMapping("/typing")`  
  Client sends `{ senderId, receiverId, typing }` → server forwards to `/topic/typing/{receiverId}`.

## Code Map

- Controllers  
  `src/main/java/.../controller/NotificationController.java`  
  `src/main/java/.../controller/MessageController.java`

- Services (core logic)  
  `src/main/java/.../service/NotificationService.java`  
  `src/main/java/.../service/MessageService.java`  
  `src/main/java/.../service/WebSocketNotificationService.java`

- Events & Listeners  
  `src/main/java/.../event/*`  
  `src/main/java/.../listener/NotificationEventListener.java`  
  `src/main/java/.../listener/MessageEventListener.java`

- Data model & Repos  
  `src/main/java/.../model/NotificationTemplate.java`  
  `src/main/java/.../model/UserNotification.java`  
  `src/main/java/.../model/Message.java`  
  `src/main/java/.../repository/NotificationTemplate.java`  
  `src/main/java/.../repository/UserNotificationRepository.java`  
  `src/main/java/.../repository/MessageRepository.java`

- DTOs & Mappers  
  `src/main/java/.../dto/*`  
  `src/main/java/.../mapper/NotificationMapper.java`  
  `src/main/java/.../mapper/MessageMapper.java`

- WebSocket config & helpers  
  `src/main/java/.../config/WebSocketConfig.java`  
  `src/main/java/.../config/AsyncConfig.java`

- Test clients (HTML)  
  `src/main/resources/static/message-client.html`  
  `src/main/resources/static/notification-client.html`  

## Development Notes

- **Batching**: With `hibernate.jdbc.batch_size=500` and non‑IDENTITY IDs (e.g., UUID/SEQUENCE), `saveAll` will use multi‑row inserts effectively.
- **Chunking**: For large batches, split into chunks (e.g., 500–1000) and call `saveAll` per chunk.
- **Async**: `@EnableAsync` + `TaskExecutor` configured in `AsyncConfig`. Adjust pool sizes for load.
- **Security**: In production, secure REST endpoints (JWT) and restrict WebSocket origins via `setAllowedOriginPatterns(...)`. Consider `convertAndSendToUser` with authenticated principals.
- **Scale‑out**: For high fan‑out, integrate a broker (Kafka/RabbitMQ) and a dedicated WS push worker; consider a transactional outbox for reliable publish.

## License

MIT or project‑specific license (update as needed).


