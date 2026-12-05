# 🌐 LingoDrop — Real-Time Cross-Lingual Room Studio

[![Java](https://img.shields.io/badge/Java-17-orange.svg?style=flat-square&logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-green.svg?style=flat-square&logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-blue.svg?style=flat-square&logo=react)](https://react.dev/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-3.4-38B2AC.svg?style=flat-square&logo=tailwind-css)](https://tailwindcss.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791.svg?style=flat-square&logo=postgresql)](https://www.postgresql.org/)
[![Resilience4j](https://img.shields.io/badge/Fault_Tolerance-Resilience4j-red.svg?style=flat-square)](https://resilience4j.readme.io/)
[![PWA](https://img.shields.io/badge/PWA-Ready-purple.svg?style=flat-square&logo=pwa)](https://web.dev/progressive-web-apps/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](LICENSE)

> **Project: LingoDrop** is a full-stack Progressive Web App (PWA) real-time chat app where participants communicate globally across language barriers. Users type messages in their native language, and the system dynamically intercepts, deduplicates, translates, and distributes customized localized payloads to every active participant in real time.

---

## ⚡ Architectural Highlights

* **Dynamic Asynchronous Fan-Out Pipeline:** An intelligent pub/sub model where the backend evaluates active room subscribers, extracts distinct target languages, and triggers concurrent translations via `CompletableFuture`. A message sent to 10 Spanish speakers and 5 Japanese speakers triggers only 2 API calls, not 15.
* **Resilient External Translation Layer:** DeepL API integration featuring **Resilience4j Circuit Breakers** (automatic fault isolation & zero-crash fallback to original text) and **Caffeine In-Memory Caching** (Window-TinyLFU eviction, 24-hour TTL, compound language-pair keying, and defense against caching failed fallbacks).
* **Dual-Mode System Design:**
  * **Casual Matchmaking (Ephemeral):** Anonymous 6-digit codes generated using `SecureRandom` and managed purely in-memory via `ConcurrentHashMap` with $O(1)$ socket-drop cleanup. Eliminates database write amplification from short-lived sessions.
  * **Ranked Channels (Persistent):** Authenticated accounts with **BCrypt password hashing**, junction-table memberships (`channel_members`), private channel invite links (`?invite=CHANNEL_ID`), and paginated chat history via non-blocking `Slice<T>`.
* **Zero-Drift Relational Persistence:** Fully managed via **Flyway Database Migrations** with strict foreign keys, cascading deletions, composite unique indexes, and timezone-aware timestamps (`TIMESTAMPTZ`).
* **Notion-Inspired Progressive Web App (PWA):** Minimalist UI built with React & Tailwind CSS. Fully installable on iOS, Android, and Desktop via Web App Manifest and an offline-resilient service worker.

---

## 🏗️ System Architecture

```mermaid
graph TD
    Client["React PWA (Vite + Tailwind CSS)"] -->|"HTTPS / REST (Auth, Channels, Room Lifecycle)"| Server["Spring Boot Backend"]
    Client -->|"WSS / STOMP (Real-Time Localized Stream)"| Server
    Server -->|"JDBC / SQL (Flyway Migrations)"| Database[("PostgreSQL")]
    Server -->|"Async REST + Circuit Breaker"| DeepL["DeepL Translation Engine"]
    Server -->|"Window TinyLFU In-Memory Cache"| Cache["Caffeine Cache (24h TTL)"]
```

---

## 🔄 Real-Time Translation Fan-Out Lifecycle

```mermaid
sequenceDiagram
    participant Sender as Alice (English)
    participant Backend as Spring Boot (LingoDrop)
    participant DeepL as DeepL Translation API
    participant Spanish as Carlos (Spanish)
    participant Japanese as Kenji (Japanese)

    Sender->>Backend: STOMP: "Hello everyone!"
    Note over Backend: Deduplicate languages:<br/>[ES: Carlos], [JA: Kenji]

    par Parallel Async Translations (CompletableFuture)
        Backend->>DeepL: POST /v2/translate (target: "ES")
        DeepL-->>Backend: 200 OK: "¡Hola a todos!"
        Backend->>Spanish: STOMP (/topic/room/10492/es): "¡Hola a todos!"
    and
        Backend->>DeepL: POST /v2/translate (target: "JA")
        DeepL-->>Backend: 200 OK: "みなさん、こんにちは！"
        Backend->>Japanese: STOMP (/topic/room/10492/ja): "みなさん、こんにちは！"
    end
    Backend->>Sender: STOMP (/topic/room/10492/en): "Hello everyone!"
```

---

## 🗄️ Relational Database Schema (Ranked Mode)

```mermaid
erDiagram
    USERS {
        uuid id PK
        string username
        string password_hash
        string native_language
        timestamp created_at
    }

    CHANNELS {
        uuid id PK
        string name
        uuid created_by FK
        boolean is_private
        timestamp created_at
    }

    CHANNEL_MEMBERS {
        uuid channel_id PK,FK
        uuid user_id PK,FK
        timestamp joined_at
    }

    MESSAGES {
        uuid id PK
        uuid channel_id FK
        uuid sender_id FK
        string original_text
        string source_language
        timestamp created_at
    }

    MESSAGE_TRANSLATIONS {
        uuid id PK
        uuid message_id FK
        string language_code
        string translated_text
    }

    USERS ||--o{ CHANNELS : "creates"
    USERS ||--o{ CHANNEL_MEMBERS: "belongs to"
    CHANNELS ||--o{ CHANNEL_MEMBERS: "has member"
    USERS ||--o{ MESSAGES: "writes"
    CHANNELS ||--o{ MESSAGES: "contains"
    MESSAGES ||--o{ MESSAGE_TRANSLATIONS: "translated into"
```

---

## 🛠️ Tech Stack & Engineering Primitives

| Component | Technology | Architectural Role |
|---|---|---|
| **Backend Framework** | Spring Boot 3.3.x (Java 17) | Core REST APIs, WebSocket STOMP broker, security |
| **Persistence** | Spring Data JPA / Hibernate 6 | Relational mapping, composite keys (`@EmbeddedId`, `@MapsId`) |
| **Schema Management** | Flyway Migrations | Version-controlled, zero-drift PostgreSQL DDL migrations |
| **Fault Tolerance** | Resilience4j | Circuit breaker states (`CLOSED`, `OPEN`, `HALF_OPEN`), fallback methods |
| **Caching Layer** | Caffeine | In-memory translation caching, 24-hour TTL, compound language-pair keying |
| **Concurrency** | `CompletableFuture`, `ConcurrentHashMap` | Atomic CAS operations, non-blocking fan-out parallel translation barrier |
| **Testing (TDD)** | JUnit 5, AssertJ, Mockito, WireMock | Hermetic integration tests, slice tests (`@DataJpaTest`, `@WebMvcTest`) |
| **Frontend** | React 18, Vite 8, Tailwind CSS | PWA studio, custom WebSocket hooks, Notion-inspired UI |
| **Real-Time Protocol** | STOMP over SockJS / WebSocket | Sub-topic pub/sub routing (`/topic/room/{code}/{lang}`) |

---

## 🚀 Getting Started

### Prerequisites
* **Java 17+** (JDK)
* **Node.js 18+** & npm
* **PostgreSQL** running locally on port `5432` with database `lingodrop_dev`
* Free **DeepL API Key** from [deepl.com/pro-api](https://www.deepl.com/pro-api)

---

### 1. Database Setup
Ensure PostgreSQL is running, then create the development database:
```sql
CREATE DATABASE lingodrop_dev;
```

---

### 2. Run the Spring Boot Backend

Navigate to the `/server` directory and launch the application with your DeepL API key:

* **On Mac / Linux / Git Bash:**
  ```bash
  cd server
  export DEEPL_API_KEY="your-deepl-api-key-here"
  ./mvnw spring-boot:run
  ```

* **On Windows (PowerShell):**
  ```powershell
  cd server
  $env:DEEPL_API_KEY="your-deepl-api-key-here"
  ./mvnw spring-boot:run
  ```

The backend starts at `http://localhost:8080`. Flyway will automatically run all migrations upon startup.

---

### 3. Run the Frontend PWA Client

Open a second terminal window and navigate to `/client`:

```bash
cd client
npm install
npm run dev
```

The frontend studio starts at `http://localhost:5173`.

---

### 4. Run the Automated Test Suite

To run all 32 unit, slice, repository, WireMock, and concurrency tests:

```bash
cd server
./mvnw test
```

```text
[INFO] Tests run: 32, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 📡 REST API Reference

### Casual Mode (Ephemeral Rooms)
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/rooms/casual` | Generates a cryptographically secure 6-digit room code |
| `GET` | `/api/v1/rooms/casual/{roomCode}/validate` | Validates room code and returns active participant count |

### Ranked Mode (Authentication)
| Method | Endpoint | Request Body | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | `{ "username", "password", "nativeLanguage" }` | Registers a new user with BCrypt hashed credentials |
| `POST` | `/api/v1/auth/login` | `{ "username", "password" }` | Authenticates user and returns profile |

### Ranked Mode (Channels & History)
| Method | Endpoint | Query / Body | Description |
|---|---|---|---|
| `POST` | `/api/v1/channels` | `{ "name", "createdBy", "isPrivate" }` | Creates a persistent public or private channel |
| `POST` | `/api/v1/channels/{id}/join` | `?userId={uuid}` | Joins a private channel via invite ID / link |
| `GET` | `/api/v1/channels` | None | Returns all public channels |
| `GET` | `/api/v1/channels/user/{userId}` | None | Returns all channels a user belongs to |
| `GET` | `/api/v1/channels/{id}/messages` | `?page=0&size=20` | Returns paginated chat history via non-blocking `Slice<T>` |

---

## 📜 STOMP WebSocket Reference

| Destination | Direction | Payload | Description |
|---|---|---|---|
| `/ws` | Handshake | None | WebSocket connection handshake endpoint (SockJS enabled) |
| `/app/chat.join/{code}` | Client $\rightarrow$ Server | `JoinRoomRequest` | Registers participant into in-memory room registry |
| `/app/chat.send/{code}` | Client $\rightarrow$ Server | `ChatMessageRequest` | Submits message to the parallel translation fan-out pipeline |
| `/app/chat.switch-language/{code}` | Client $\rightarrow$ Server | `LanguageSwitchRequest` | Updates user's target language mid-session |
| `/topic/room/{code}/{lang}` | Server $\rightarrow$ Client | `ChatMessageResponse` | Real-time localized message stream for specific language |
| `/topic/room/{code}/events` | Server $\rightarrow$ Client | `PresenceEvent` | Presence notifications (joins, leaves, language switches) |

---

## 📂 Monorepo Structure

```text
lingodrop/
├── docs/
│   └── architecture/
│       └── RFC-001-system-overview.md     # Architectural design RFC & diagrams
├── server/
│   ├── pom.xml                           # Maven dependencies & plugins
│   └── src/
│       ├── main/
│       │   ├── java/com/lingodrop/server/
│       │   │   ├── config/               # WebSocket, CORS, RestClient, Cache, Security
│       │   │   ├── controller/           # REST & STOMP controllers
│       │   │   ├── dto/                  # Immutable Java records
│       │   │   ├── exception/            # Global exception advice
│       │   │   ├── listener/             # Socket disconnect event listeners
│       │   │   ├── model/                # JPA domain entities & composite keys
│       │   │   ├── repository/           # Spring Data JPA repositories
│       │   │   └── service/              # Translation, registry, fan-out, auth
│       │   └── resources/
│       │       ├── application.yml       # Dev configuration
│       │       └── db/migration/         # Flyway version-controlled SQL scripts
│       └── test/                         # 32 slice, repository, WireMock & unit tests
├── client/
│   ├── index.html                        # PWA entrypoint
│   ├── package.json                      # React, Vite, Tailwind, STOMP dependencies
│   ├── public/
│   │   ├── manifest.json                 # Web App Manifest
│   │   └── sw.js                         # Offline caching service worker
│   ├── src/
│   │   ├── components/                   # Lobby, ChatStudio, Presence drawer
│   │   ├── constants/                    # Supported languages list
│   │   ├── hooks/                        # useWebSocketChat STOMP hook
│   │   └── services/                     # REST API client
│   └── tailwind.config.js                # Tailwind CSS styling configuration
└── README.md
```

---

## 📄 License
This project is open-source under the [MIT License](LICENSE).

Developed with strict Test-Driven Development (TDD) by [Hanish](https://github.com/Hanish511).