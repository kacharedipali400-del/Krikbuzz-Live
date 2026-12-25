# Krikbuzz Live – System Architecture

## 1. Overview

Krikbuzz Live follows a frontend-backend architecture. The React frontend communicates with the Spring Boot backend using REST APIs and WebSocket connections. MySQL stores users, matches, deliveries, predictions, chat messages, and commentary.

## 2. Architecture Diagram

```text
          USER
            |
            v
      React Frontend
            |
       Axios / WebSocket
            |
            v
     Spring Boot Backend
            |
     +------+------+
     |      |      |
     v      v      v
   Auth   Match   Chat
   API    APIs    API
     |      |      |
     +------+------+
            |
            v
       Service Layer
            |
     +------+-------+
     |      |       |
     v      v       v
 Prediction Commentary Match
  Service    Service  Assistant
            |
            v
        Repository
            |
            v
         MySQL
```

## 3. Technology Architecture

### Frontend
- React.js for the user interface.
- Axios for REST API communication.
- WebSocket for live cricket updates.
- CSS for responsive styling.

### Backend
- Java 17 and Spring Boot.
- Spring Security for authentication and authorization.
- JWT for token-based authentication.
- Spring Data JPA for database operations.
- WebSocket for live match delivery.

### Database
- MySQL for persistent storage.

## 4. Main Modules

### Authentication Module
Handles user registration and login. Passwords are encrypted using BCrypt, and JWT tokens are used for authenticated requests.

### Live Match Module
Stores ball-by-ball information and updates the match scoreboard. WebSocket broadcasts live delivery updates to connected clients.

### Prediction Module
Allows users to predict the runs scored in an over. Predictions are checked against actual over results and points are awarded.

### Leaderboard Module
Displays users ranked according to prediction points.

### Fan Chat Module
Allows fans to exchange messages. Keyword-based moderation and message rate limiting help control chat activity.

### Commentary Module
Generates rule-based commentary asynchronously using delivery information.

### Match Assistant Module
Answers supported questions using stored match information and refuses questions that cannot be answered from available data.

## 5. Database Design

Main database: `krikbuzz_live`

| Table / Entity | Purpose |
|---|---|
| Users | Stores user account details and roles |
| Match | Stores match information and scoreboard |
| Ball | Stores ball-by-ball delivery information |
| Prediction | Stores user predictions and points |
| ChatMessage | Stores fan chat messages |
| AICommentary | Stores generated commentary |

Additional entities in the project include:
- Match-related records
- User-related records
- Prediction scoring records

## 6. Important Design Decisions

- REST APIs are used for normal client-server communication.
- WebSocket is used for live delivery updates.
- MySQL provides persistent data storage.
- BCrypt protects stored passwords.
- JWT supports stateless authentication.
- Asynchronous processing is used for commentary generation.
- Prediction scoring is handled separately from prediction submission.

## 7. Current Limitations

- The demo simulator uses predefined delivery data.
- The current implementation focuses on one demo match.
- Commentary and Match Assistant use rule-based logic, not an external LLM.
- Chat uses periodic API refresh rather than WebSocket broadcasting.

## 8. Future Improvements

- Integrate a live cricket data provider.
- Add an external LLM for AI-powered commentary and match questions.
- Use WebSocket for real-time fan chat.
- Add support for multiple simultaneous matches.
- Improve automated testing and deployment.

