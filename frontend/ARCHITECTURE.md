# Krikbuzz Live – System Architecture

## 1. Overview

Krikbuzz Live is a full-stack cricket application. The React frontend communicates with a Java Spring Boot backend using REST APIs and WebSocket. MySQL stores application data.

## 2. Architecture Diagram

```text
             USER
               |
               v
         React Frontend
               |
        REST API / WebSocket
               |
               v
       Spring Boot Backend
               |
       +-------+--------+
       |       |        |
       v       v        v
   Auth API  Match API  Chat API
       |       |        |
       +-------+--------+
               |
               v
          Service Layer
               |
       +-------+--------+
       |       |        |
       v       v        v
  Prediction Commentary Match
   Service    Service   Assistant
               |
               v
          Repository
               |
               v
             MySQL
```

## 3. Technology Stack

**Frontend**
- React.js
- JavaScript
- CSS
- Axios
- WebSocket

**Backend**
- Java 17
- Spring Boot
- Spring Security
- Spring Data JPA
- JWT
- REST APIs

**Database**
- MySQL 8

## 4. Main Modules

1. Authentication – signup, login, password encryption and JWT.
2. Live Match – scoreboard and ball-by-ball updates.
3. Prediction – over-based predictions and scoring.
4. Leaderboard – ranking based on prediction points.
5. Fan Chat – messaging, moderation and rate limiting.
6. Commentary – asynchronous rule-based commentary.
7. Match Assistant – answers questions using stored match data.

## 5. Database

Main database: `krikbuzz_live`

Main entities include:

- Users
- Match
- Ball
- Prediction
- ChatMessage
- AICommentary

Additional entities may be present in the implementation.

## 6. Design Decisions

- REST APIs handle standard client-server requests.
- WebSocket delivers live match updates.
- MySQL stores persistent application data.
- BCrypt encrypts passwords.
- JWT supports authentication.
- Asynchronous processing generates commentary.
- Prediction scoring is handled separately.

## 7. Current Limitations

- The simulator uses predefined delivery data.
- The current demo focuses on one match.
- Commentary and Match Assistant use rule-based logic, not an external LLM.
- Chat uses periodic API refresh.

## 8. Future Improvements

- Integrate a live cricket data provider.
- Add external LLM integration.
- Support real-time chat using WebSocket.
- Support multiple simultaneous matches.
- Add automated tests and deployment.