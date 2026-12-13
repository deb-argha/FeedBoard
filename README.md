# FeedBoard – Real-Time Anonymous Feedback Platform

<p align="center">
  <strong>A real-time platform for collecting, sharing, and discussing anonymous feedback.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-25-orange?logo=openjdk" alt="Java 25" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/React-Frontend-61DAFB?logo=react" alt="React" />
  <img src="https://img.shields.io/badge/PostgreSQL-Database-4169E1?logo=postgresql" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/WebSocket-Real--Time-black" alt="WebSocket" />
</p>

---

## Overview

**FeedBoard** is a full-stack anonymous feedback platform that allows users to create shareable feedback boards where participants can submit ideas, suggestions, questions, and complaints without creating an account.

Each board comes with a unique public URL that can be shared with anyone. Participants can submit feedback, upvote existing posts, and see other submissions.

Powered by **Spring Boot and WebSocket**, FeedBoard provides real-time synchronization, ensuring that new posts and voting updates are instantly reflected across connected users without requiring a page refresh.

## Key Features

- **Anonymous Feedback:** Submit feedback without requiring user registration.
- **Shareable Boards:** Generate unique public URLs for every feedback board.
- **Real-Time Updates:** Instantly synchronize new posts and voting activity using WebSocket.
- **Voting System:** Upvote and remove votes from feedback submissions.
- **Categorized Feedback:** Organize submissions into Ideas, Questions, and Complaints.
- **Sorting and Filtering:** Browse feedback by popularity, recency, and category.
- **Board Moderation:** Board owners can remove inappropriate submissions or delete the board.
- **Responsive Interface:** Works across desktop and mobile devices.
- **Comments:** Planned for a later phase; not implemented yet.

## Tech Stack

### Backend

| Technology        | Purpose                         |
| ----------------- | ------------------------------- |
| Java 25           | Backend programming language    |
| Spring Boot 4.2.0 | Backend framework               |
| Spring Web MVC    | REST API development            |
| Spring Data JPA   | Database persistence            |
| Hibernate         | ORM                             |
| Flyway            | Database migrations             |
| Spring Validation | Request validation              |
| Spring WebSocket  | Real-time communication         |
| STOMP             | WebSocket messaging protocol    |
| Maven (wrapper)   | Dependency management and build |

### Frontend

| Technology  | Purpose                                |
| ----------- | -------------------------------------- |
| React       | Component-based UI development         |
| Vite        | Frontend development and build tooling |
| Custom CSS  | Responsive, hand-written styling       |
| Fetch API   | HTTP client                            |
| History API | Lightweight client-side navigation     |
| STOMP.js    | WebSocket client                       |
| Vitest      | Frontend tests                         |

### Database & Tools

| Technology   | Purpose             |
| ------------ | ------------------- |
| PostgreSQL   | Relational database |
| H2 (tests)   | In-memory test database |
| pnpm         | Frontend package manager |
| Git & GitHub | Version control     |

## System Architecture

FeedBoard follows a **Modular Monolithic Architecture**, keeping the backend organized into independent feature modules while maintaining a single deployable Spring Boot application.

```text
                 ┌──────────────────────────┐
                 │       React Frontend     │
                 │           Vite           │
                 └────────────┬─────────────┘
                              │
                 ┌────────────┴─────────────┐
                 │                          │
            REST APIs                  WebSocket
             (Fetch)                 (STOMP Protocol)
                 │                          │
                 ▼                          ▼
        ┌────────────────────────────────────────┐
        │              Spring Boot               │
        │                                        │
        │  ┌──────────────┐  ┌────────────────┐  │
        │  │ Controllers  │  │ WebSocket      │  │
        │  │              │  │ Broker         │  │
        │  └──────┬───────┘  └───────┬────────┘  │
        │         │                  │           │
        │         ▼                  │           │
        │  ┌──────────────────┐      │           │
        │  │ Service Layer    │◄─────┘           │
        │  │ Business Logic   │                  │
        │  └────────┬─────────┘                  │
        │           │                            │
        │           ▼                            │
        │  ┌──────────────────┐                  │
        │  │ Repository Layer │                  │
        │  │ Spring Data JPA  │                  │
        │  └────────┬─────────┘                  │
        └───────────┼────────────────────────────┘
                    │
                    ▼
             ┌──────────────┐
             │  PostgreSQL  │
             └──────────────┘
```

### Communication Flow

**REST API Communication**

1. The React frontend sends an HTTP request using the Fetch API.
2. Spring Boot controllers receive and validate incoming requests.
3. The service layer executes business logic.
4. Spring Data JPA repositories interact with PostgreSQL.
5. The backend returns an appropriate response to the frontend.

**Real-Time Communication**

1. A participant creates a post or casts a vote.
2. The backend processes and persists the operation.
3. After the database transaction commits, the backend publishes a WebSocket event.
4. The STOMP broker broadcasts the event to all clients subscribed to that board.
5. Connected React clients update their interfaces automatically.

## Database Design

The database consists of three implemented tables, managed by Flyway migrations in `backend/src/main/resources/db/migration`.

| Table        | Description                                             |
| ------------ | ------------------------------------------------------- |
| `boards`     | Stores feedback board information and owner credentials |
| `posts`      | Stores feedback submissions associated with a board     |
| `post_votes` | Tracks participant votes on individual posts            |

A `comments` table is planned for a later phase and does not exist yet.

### Entity Relationships

```text
Board
  │
  │  One-to-Many
  ▼
Post
  │
  └──────── One-to-Many ────────► Vote
```

### Important Database Constraints

- Every board has a unique share code.
- Every post belongs to a valid board.
- Every vote belongs to a valid post.
- A unique constraint on `(post_id, voter_key_hash)` prevents duplicate votes from the same browser identity.
- Foreign keys with `ON DELETE CASCADE` keep data consistent when a board or post is deleted.

## Project Structure

```text
FeedBoard/
│
├── backend/
│   ├── src/main/java/com/feedboard/
│   │   ├── FeedBoardApplication.java
│   │   ├── board/
│   │   ├── comment/       (reserved for a later phase)
│   │   ├── common/
│   │   ├── config/
│   │   ├── post/
│   │   ├── realtime/
│   │   └── vote/
│   ├── src/main/resources/
│   │   ├── application.properties   (reads settings from environment variables)
│   │   └── db/migration/
│   ├── src/test/java/com/feedboard/
│   ├── mvnw, mvnw.cmd, .mvn/        (Maven wrapper)
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   ├── app/
│   │   ├── components/
│   │   ├── hooks/
│   │   ├── pages/
│   │   ├── utils/
│   │   ├── feedState.js
│   │   ├── main.jsx
│   │   └── styles.css
│   ├── index.html
│   └── package.json
│
└── README.md
```

## API Overview

All REST endpoints are versioned under:

```text
/api/v1
```

### Board APIs

| Method | Endpoint              | Description                 |
| ------ | --------------------- | --------------------------- |
| POST   | `/boards`             | Create a new feedback board |
| GET    | `/boards/{shareCode}` | Retrieve board details      |
| DELETE | `/boards/{shareCode}` | Delete a board (owner only) |

### Post APIs

| Method | Endpoint                             | Description                |
| ------ | ------------------------------------ | -------------------------- |
| POST   | `/boards/{shareCode}/posts`          | Submit feedback            |
| GET    | `/boards/{shareCode}/posts`          | Retrieve posts; requires `X-Voter-Key`, returns viewer-specific `voted` state, and accepts optional `sort` and `category` (`IDEA`, `QUESTION`, or `COMPLAINT`) |
| DELETE | `/boards/{shareCode}/posts/{postId}` | Delete a post (owner only) |

### Voting APIs

| Method | Endpoint                                   | Description      |
| ------ | ------------------------------------------ | ---------------- |
| POST   | `/boards/{shareCode}/posts/{postId}/votes` | Upvote a post    |
| DELETE | `/boards/{shareCode}/posts/{postId}/votes` | Remove an upvote |

Owner-only operations require the `X-Owner-Token` header; voting and listing require `X-Voter-Key`.

### WebSocket Configuration

**Connection Endpoint**

```text
/ws
```

**Board Subscription**

```text
/topic/boards/{shareCode}
```

**Supported Event Types**

```text
post.created
post.deleted
vote.updated
```

Clients can subscribe only to a single board topic and cannot publish to the broker (see Security Considerations).

## Getting Started

Follow these instructions to run FeedBoard locally.

### Prerequisites

- Java 25 (JDK)
- Node.js (22 or newer recommended) and [pnpm](https://pnpm.io/)
- PostgreSQL
- Git

Maven does not need to be installed; the project includes the Maven wrapper.

### 1. Clone the Repository

```bash
git clone https://github.com/deb-argha/FeedBoard.git
cd FeedBoard
```

### 2. Create the PostgreSQL Database

Make sure PostgreSQL is running, then create an empty database:

```bash
psql -U postgres -c "CREATE DATABASE feedboard;"
```

Flyway creates all tables automatically the first time the backend starts.

### 3. Configure the Backend

The backend reads its database settings from environment variables. No credentials are stored in the repository.

| Variable                      | Example                                       | Required |
| ----------------------------- | --------------------------------------------- | -------- |
| `FEEDBOARD_DATABASE_URL`      | `jdbc:postgresql://localhost:5432/feedboard`  | Yes      |
| `FEEDBOARD_DATABASE_USERNAME` | `postgres`                                    | Yes      |
| `FEEDBOARD_DATABASE_PASSWORD` | *(your PostgreSQL password)*                  | Yes      |
| `FEEDBOARD_FRONTEND_ORIGIN`   | `http://localhost:5173` (default)             | No       |

Windows (PowerShell), for the current terminal session:

```powershell
$env:FEEDBOARD_DATABASE_URL = "jdbc:postgresql://localhost:5432/feedboard"
$env:FEEDBOARD_DATABASE_USERNAME = "postgres"
$env:FEEDBOARD_DATABASE_PASSWORD = "your-password"
```

macOS / Linux:

```bash
export FEEDBOARD_DATABASE_URL=jdbc:postgresql://localhost:5432/feedboard
export FEEDBOARD_DATABASE_USERNAME=postgres
export FEEDBOARD_DATABASE_PASSWORD=your-password
```

`FEEDBOARD_FRONTEND_ORIGIN` must be one exact origin (for example `https://example.com`): no trailing slash, no path, and no wildcard, or the backend will refuse to start.

### 4. Run the Backend

```bash
cd backend
./mvnw spring-boot:run
```

On Windows:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The backend starts at `http://localhost:8080`.

### 5. Run the Frontend

Open a new terminal:

```bash
cd frontend
pnpm install
pnpm dev
```

The frontend is available at `http://localhost:5173`. In development it talks to `http://localhost:8080` by default; to use a different backend, create `frontend/.env.local` containing `VITE_API_BASE_URL=http://your-backend-origin` (the server origin only, not the `/api/v1` path).

### Run Tests and Build

Backend (from `backend`):

```bash
./mvnw clean verify
```

On Windows: `.\mvnw.cmd clean verify`. The tests use an in-memory H2 database and do not touch your local PostgreSQL.

Frontend (from `frontend`):

```bash
pnpm test
```

A production frontend build requires the backend address to be set, and fails with a clear message if it is missing:

```bash
VITE_API_BASE_URL=https://your-backend-origin pnpm build
```

On Windows PowerShell, set `$env:VITE_API_BASE_URL = "https://your-backend-origin"` first, then run `pnpm build`.

## Security Considerations

FeedBoard uses anonymous participation while protecting board-owner operations.

- Owner management tokens are generated with a secure random generator (256 bits), stored only as hashes, and compared in constant time.
- Owner-only operations require a valid management token.
- Voter keys are hashed before database storage.
- Database constraints prevent duplicate votes for the same voter key and post.
- Request validation protects against invalid or oversized input; request bodies default to a 16 KiB limit.
- All user content is rendered as plain text in React, and all database access uses parameterised queries.
- CORS and WebSocket origins use the same exact HTTP(S) frontend origin; wildcards and URL paths are rejected.
- A STOMP channel interceptor lets clients subscribe only to a single board topic (`/topic/boards/{shareCode}`) and rejects any message a client tries to publish, so one visitor cannot read other boards' activity or inject fake events.
- In-memory rate limits default to 5 board creations per hour per IP, 10 post submissions per minute per IP, and 30 vote changes per minute per voter key/IP pair. Limits are configurable through the `feedboard.rate-limit.*` Spring properties.
- Rate-limit buckets are held only in process memory and reset on restart. Behind a reverse proxy, the backend must be configured to see the real client IP.

**Note:** Anonymous participation does not guarantee verified unique human identities. Browser-based voter keys provide lightweight duplicate-vote prevention rather than strong identity verification.

## Known Limitations

- The real-time broker and the rate limiter live in the memory of a single backend process, so the app is designed to run as one instance.
- The post list is not paginated; it returns every post on a board.
- Votes are a soft signal, because anyone can generate new voter keys.
- Board links never expire; they are valid until the owner deletes the board.

## Development Roadmap

- [x] Initialize Spring Boot backend with PostgreSQL migrations.
- [x] Implement board creation and retrieval.
- [x] Implement feedback submission and retrieval.
- [x] Implement voting functionality and category filtering.
- [x] Implement owner-token-based moderation.
- [x] Configure WebSocket and STOMP communication.
- [x] Restrict WebSocket subscriptions and block client-published events.
- [x] Build responsive feedback board interface.
- [x] Integrate frontend with REST APIs.
- [x] Implement real-time UI updates.
- [x] Add focused tests and exception handling.
- [ ] Implement comments.
- [ ] Deploy frontend and backend.
- [ ] Add screenshots and live demo link.

## Future Enhancements

- Private boards with invitation-based access.
- User authentication and multiple board moderators.
- Search and pagination.
- Additional reactions beyond upvotes.
- Spam detection and distributed rate limiting with shared storage.
- Export feedback as CSV.
- GitHub Actions CI.
- Redis-backed messaging for multi-instance deployments.

## Learning Objectives

FeedBoard is designed to demonstrate practical full-stack engineering concepts:

- Designing RESTful APIs with Spring Boot.
- Building a layered backend architecture.
- Implementing entity relationships with Spring Data JPA and Flyway migrations.
- Designing relational database constraints.
- Implementing real-time communication using WebSocket and STOMP, and securing it.
- Developing reusable React components.
- Integrating frontend and backend services.
- Managing application state and asynchronous updates.
- Handling validation, exceptions, and authorization.
- Preparing an application for deployment (configuration, secrets handling, build checks).


## Contributing

Contributions, suggestions, and improvements are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Implement your changes.
4. Test your implementation.
5. Submit a pull request.

## License

This project is currently intended for educational and portfolio purposes.

A formal open-source license can be added before public distribution.

---

<p align="center">
  <strong>FeedBoard</strong><br/>
  <em>Every voice matters. Every idea counts.</em>
</p>