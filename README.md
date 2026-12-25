# Krikbuzz Live 🏏

A real-time cricket match centre with live scores, ball-by-ball updates, predictions, leaderboard, fan chat, and Match Assistant.

## Features
- User signup and login with JWT authentication.
- Live cricket scoreboard.
- WebSocket-based ball updates.
- Over-based fan predictions.
- Prediction scoring and leaderboard.
- Fan chat with moderation and rate limiting.
- Asynchronous rule-based commentary.
- Match Assistant using stored match data.

## Technology Stack
- Frontend: React.js, JavaScript, CSS, Axios.
- Backend: Java 17, Spring Boot, Spring Security, Spring Data JPA.
- Database: MySQL 8.
- Communication: REST APIs and WebSocket.

## Requirements
- Java 17
- MySQL 8
- Node.js and npm

## Setup

### Database
Create the database:

```sql
CREATE DATABASE krikbuzz_live;
```

Configure `backend/src/main/resources/application.properties` and set your database environment variables:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

### Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend: `http://localhost:8080`

### Frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Frontend: `http://localhost:5173`

## Main API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Health check |
| POST | `/api/auth/signup` | Registration |
| POST | `/api/auth/login` | Login |
| GET | `/api/matches` | Get matches |
| GET | `/api/matches/{id}/balls` | Get ball updates |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| POST | `/api/matches/{id}/chat` | Send chat message |

## Testing
- Signup and login tested.
- Live scoreboard and WebSocket connection verified.
- Prediction submission and leaderboard verified.
- Chat success, moderation (422), and rate limiting (429) tested.
- Match Assistant tested with supported and unsupported questions.

## AI Implementation
Commentary and Match Assistant currently use rule-based logic. Chat moderation uses keyword-based checks. No external LLM integration is implemented.

## Security
- Passwords are encrypted using BCrypt.
- JWT authentication is implemented.
- Never commit actual database passwords or JWT secrets to GitHub.

## Current Limitations
- Predefined match simulation.
- Demo focuses on one match.
- Chat uses periodic API refresh rather than WebSocket broadcasting.