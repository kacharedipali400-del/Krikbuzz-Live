# Krikbuzz Live – Architecture

## Overview
Krikbuzz Live is a full-stack cricket application built with React, Spring Boot, and MySQL.

## Architecture

```text
User
 |
React Frontend
 |
REST API / WebSocket
 |
Spring Boot Backend
 |
Service Layer
 |
Repository Layer
 |
MySQL Database
```

## Technologies
- React.js – User interface
- Java 17 – Backend programming
- Spring Boot – Backend framework
- Spring Security and JWT – Authentication
- Spring Data JPA – Database operations
- MySQL – Data storage
- WebSocket – Live match updates

## Main Modules
1. Authentication
2. Live Match and Scoreboard
3. Ball-by-Ball Updates
4. Prediction and Scoring
5. Leaderboard
6. Fan Chat and Moderation
7. Match Commentary
8. Ask the Match

## Main Database Entities
- Users
- Match
- Ball
- Prediction
- ChatMessage
- AICommentary

## Design Decisions
- REST APIs for standard requests.
- WebSocket for live score updates.
- JWT for authenticated requests.
- BCrypt for password encryption.
- Asynchronous processing for commentary.

## Limitations
- Predefined match simulation.
- Rule-based commentary and Match Assistant.
- Chat uses periodic API refresh.

## Future Improvements
- Live cricket data integration.
- External LLM integration.
- Real-time chat using WebSocket.
- Multiple match support.