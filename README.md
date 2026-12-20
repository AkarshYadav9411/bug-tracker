# BugFlow

BugFlow is a bug tracking and project management application for teams that want to organize projects, assign work, track issues, and keep progress visible in one place.

The backend uses Java 21 and Spring Boot, while the frontend is built with React, Vite, Tailwind CSS, and Recharts.

## What you can do

- Create an account and sign in securely with JWT authentication
- Manage projects and add or remove project members
- Create, assign, prioritize, and move tickets through a Kanban board
- Leave comments and review ticket activity
- Upload and download ticket attachments
- Receive live notifications
- View project and team progress on the dashboard
- Switch between light and dark themes

Users can have one or more of these roles:

- **ADMIN**
- **PROJECT_MANAGER**
- **DEVELOPER**

## Prerequisites

Before starting the project, make sure you have:

- Java 21
- Maven (the included Maven wrapper can be used instead)
- Node.js 18 or newer
- PostgreSQL or a Neon PostgreSQL database
- Docker Desktop, if you want to run the project with Docker

## Run the project locally

### 1. Configure the database

Copy `.env.example` to `.env`, then add your PostgreSQL or Neon connection details.

For a local PostgreSQL database, a typical configuration looks like this:

```properties
DATABASE_URL=jdbc:postgresql://localhost:5432/bugflow
DATABASE_USERNAME=bugflow
DATABASE_PASSWORD=<your-password>
JWT_SECRET=<a-long-random-base64-secret>
JWT_EXPIRATION=PT15M
CORS_ALLOWED_ORIGINS=http://localhost:5173
```

`JWT_SECRET` must be a Base64-encoded value representing at least 32 bytes.

### 2. Start the backend

From the project root, set your environment variables and run:

```powershell
$env:DATABASE_URL="jdbc:postgresql://localhost:5432/bugflow"
$env:DATABASE_USERNAME="bugflow"
$env:DATABASE_PASSWORD="<your-password>"
$env:JWT_SECRET="<your-base64-encoded-secret>"

.\mvnw.cmd spring-boot:run
```

The API will be available at `http://localhost:8080`.

Swagger documentation is available at:

- `http://localhost:8080/swagger-ui/index.html`
- `http://localhost:8080/v3/api-docs`

### 3. Start the frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

The frontend uses `http://localhost:8080/api` by default. To override it, create `frontend/.env.local`:

```properties
VITE_API_URL=http://localhost:8080/api
VITE_WS_URL=ws://localhost:8080/ws
```

## Run with Docker

First add your real database credentials and JWT secret to `.env`.

Then start both services:

```powershell
docker compose up --build
```

The frontend is available at `http://localhost`. Docker Compose also starts the backend on port `8080` and creates a separate volume for uploaded files.

## Run tests

Backend:

```powershell
.\mvnw.cmd clean test
```

Frontend:

```powershell
cd frontend
npm test
npm run build
```

The backend test suite uses H2 and does not connect to or modify your Neon database.

## Main API endpoints

- Authentication: `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`
- Users: `/api/users`
- Projects: `/api/projects`
- Project teams: `/api/projects/{projectId}/team`
- Tickets: `/api/tickets`
- Comments: `/api/tickets/{ticketId}/comments`
- Attachments: `/api/tickets/{ticketId}/attachments`
- Notifications: `/api/notifications`
- Dashboard: `/api/dashboard`
