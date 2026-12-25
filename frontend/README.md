# Krikbuzz Live 🏏

A real-time cricket match centre with live scores, ball-by-ball commentary, fan predictions, leaderboard, chat, and Match Assistant.

## Features

- User signup and login with JWT authentication.
- Live cricket scoreboard.
- Ball-by-ball updates using WebSocket.
- Over-based fan predictions.
- Prediction scoring and leaderboard.
- Fan chat with moderation and rate limiting.
- Asynchronous match commentary.
- Ask the Match using stored match data.

## Technology Stack

**Frontend:** React.js, JavaScript, CSS, Axios, WebSocket.

**Backend:** Java 17, Spring Boot, Spring Security, Spring Data JPA, REST APIs.

**Database:** MySQL 8.

## Project Structure

- `backend/` – Spring Boot application.
- `frontend/` – React application.
- `README.md` – Project documentation.
- `ARCHITECTURE.md` – System architecture.

## Prerequisites

- Java 17
- MySQL 8
- Node.js and npm
- VS Code

## Setup Instructions

### 1. Database

Create the database in MySQL:

```sql
CREATE DATABASE krikbuzz_live;
```

Configure the database connection in `backend/src/main/resources/application.properties`.

Set these environment variables before starting the backend:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

### 2. Start Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend URL: `http://localhost:8080`

### 3. Start Frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Frontend URL: `http://localhost:5173`

## Main APIs

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Health check |
| POST | `/api/auth/signup` | User registration |
| POST | `/api/auth/login` | User login |
| GET | `/api/matches` | Get matches |
| GET | `/api/matches/{id}/balls` | Get ball updates |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| POST | `/api/matches/{id}/chat` | Send chat message |

## Testing

- Authentication and login tested.
- Live scoreboard and WebSocket connection verified.
- Prediction submission and leaderboard verified.
- Chat success, moderation (HTTP 422), and rate limiting (HTTP 429) tested.
- Ask the Match tested with supported and unsupported questions.

## AI Implementation Notes

- Commentary uses asynchronous, rule-based generation.
- Ask the Match uses stored match data and predefined response logic.
- Chat moderation uses keyword-based checks.
- No external LLM integration is currently implemented.

## Limitations

- The simulator uses predefined delivery data.
- The demo currently focuses on one match.
- Chat uses periodic API refresh instead of WebSocket broadcasting.

## Security

- Passwords are encrypted using BCrypt.
- JWT authentication is implemented.
- Never upload database passwords, JWT secrets, or other credentials to GitHub.