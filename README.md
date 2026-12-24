# JobTrack: Job Application Tracker

A full-stack web app to track job applications, interviews and follow-ups in one place. Built with React, Spring Boot and PostgreSQL, with user accounts and a live deployment.

**Live demo:** https://job-application-tracker-nine-red.vercel.app/

> The backend runs on a free host. If the app has been idle, the first request can take up to 30 seconds to wake up.

## About the Project

JobTrack lets each user keep a private record of their job applications, see where every application stands, schedule interviews, set follow-up reminders and view analytics about their job search.

I built it to practise full-stack development: REST APIs, authentication, database migrations, automated testing and deployment.

## Screenshots

### Login
![JobTrack Login](screenshots/login.png)

### Overview
![JobTrack Overview](screenshots/overview.png)

### Applications
![JobTrack Applications](screenshots/applications.png)

### Interviews
![JobTrack Interviews](screenshots/interviews.png)

### Analytics Overview
![JobTrack Analytics Overview](screenshots/analytics-overview.png)

### Analytics – Status
![JobTrack Analytics Status](screenshots/analytics-status.png)

### Analytics – Trends
![JobTrack Analytics Trends](screenshots/analytics-trends.png)

## Features

- **Accounts:** register, log in and log out. Every user sees only their own data.
- **Applications:** create, view, edit and delete applications with company, title, location, job type, salary, applied date, job URL, notes and follow-up date.
- **Search, filter and sort:** search by company name, filter by status, sort, and page through results.
- **Status history:** every status change is recorded and shown as a timeline.
- **Interviews:** schedule interviews per application with a round and a status (Scheduled, Completed, Postponed, Missed, Cancelled). Scheduling an interview moves the application to Interview.
- **Follow-up reminders:** set a follow-up date and see what is due on the Overview page.
- **Dashboard and analytics:** status counts, funnel, weekly activity, locations and salary ranges.
- **Input validation and error handling:** clear error responses for invalid requests and missing records.
- **Responsive UI:** works on phone, tablet and desktop.
- **API documentation:** Swagger UI (local development only).
- **Automated testing:** 174 backend tests covering services, controllers, validation, security and data isolation.

## Technologies Used

| Technology | Purpose |
|---|---|
| React 19 and Vite | Frontend |
| Java 21 | Programming language |
| Spring Boot 4.1.2 | Backend framework |
| Spring Security, JWT, BCrypt | Authentication and password hashing |
| Spring Data JPA and Hibernate | Database operations |
| PostgreSQL | Relational database |
| Flyway | Versioned database migrations |
| Maven | Build and dependency management |
| Jakarta Validation | Input validation |
| JUnit, Mockito, MockMvc | Automated testing |
| Swagger / OpenAPI | API documentation |
| Docker | Backend container |
| Vercel, Render, Neon | Hosting for frontend, backend and database |

## Security

- Passwords are hashed with BCrypt.
- Access tokens expire after 15 minutes. Refresh tokens last 14 days, can be used once, and only their SHA-256 hash is stored. Reusing an old refresh token revokes that user's sessions.
- Every query is limited to the logged-in user. Another user's record returns 404.
- Login rate limiting (HTTP 429), a strict CORS allow-list, and a Content-Security-Policy on the frontend.
- Secrets come from environment variables and are never committed.
- API documentation is turned off in production.

## Project Structure

```text
job-application-tracker
 ├── Dockerfile
 ├── DEPLOYMENT.md
 ├── src
 │    ├── main
 │    │    ├── java/com/sneha/jobapplicationtracker
 │    │    │    ├── controller
 │    │    │    ├── service
 │    │    │    ├── repository
 │    │    │    ├── entity
 │    │    │    ├── dto
 │    │    │    ├── enums
 │    │    │    ├── exception
 │    │    │    ├── security
 │    │    │    └── JobApplicationTrackerApplication.java
 │    │    └── resources
 │    │         ├── application.properties
 │    │         ├── application-prod.properties
 │    │         └── db/migration
 │    └── test
 │         └── java/com/sneha/jobapplicationtracker
 └── frontend
      └── src
```

## API Overview

All endpoints except the authentication ones need a valid `Authorization: Bearer <token>` header.

Authentication (public):

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Log in and receive tokens |
| POST | `/api/auth/refresh` | Exchange a refresh token for new tokens |
| POST | `/api/auth/logout` | Revoke the refresh token |
| GET | `/api/auth/me` | Current user (needs a token) |

Applications (needs a token):

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/applications` | Create a job application |
| GET | `/api/applications` | Retrieve all applications |
| GET | `/api/applications/{id}` | Retrieve an application by ID |
| PUT | `/api/applications/{id}` | Update an application |
| DELETE | `/api/applications/{id}` | Delete an application |
| GET | `/api/applications/search?companyName=Google` | Search by company name |
| GET | `/api/applications/filter?status=Applied` | Filter by status |
| GET | `/api/applications/dashboard/stats` | Dashboard statistics |
| GET | `/api/applications/page?page=0&size=5` | Paginated applications |

Interview, analytics and status-history endpoints are listed in Swagger UI when you run the project locally.

## Application Statuses

- Applied
- Assessment
- Interview
- Offered
- Rejected
- Withdrawn

## Sample API Request

### Create a Job Application

**POST** `/api/applications` with the header `Authorization: Bearer <your-token>`

```json
{
  "companyName": "Google",
  "jobTitle": "Software Engineer",
  "location": "Bangalore",
  "jobType": "Full-time",
  "status": "Applied",
  "appliedDate": "2026-11-14",
  "jobUrl": "https://careers.google.com/jobs/results/123456",
  "salary": 2500000,
  "notes": "Applied through LinkedIn"
}
```

Successful response: `201 Created`

## Swagger API Documentation

After starting the backend locally, visit:

```text
http://localhost:8080/swagger-ui.html
```

OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Swagger is disabled in production.

## Getting Started

### Prerequisites

- JDK 21
- Node.js 20 or newer
- PostgreSQL
- IntelliJ IDEA (or another Java IDE)
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/codesbysneha/job-application-tracker.git
```

### 2. Create the PostgreSQL Database

```sql
CREATE DATABASE job_application_tracker;
```

Flyway creates all tables the first time the backend starts.

### 3. Set Environment Variables

In the IntelliJ PowerShell terminal:

```powershell
$env:DB_PASSWORD = "your-postgresql-password"

$bytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

The last four lines generate a random JWT secret for this terminal session. `openssl rand -base64 48` also works.

**Important:** Never commit your database password or JWT secret to GitHub. The app will not start with a weak or missing `JWT_SECRET`.

### 4. Run the Backend

```powershell
.\mvnw.cmd spring-boot:run
```

The backend starts at `http://localhost:8080`.

### 5. Run the Frontend

```powershell
cd frontend
copy .env.example .env
npm install
npm run dev
```

The app opens at `http://localhost:5173`.

### 6. Run Automated Tests

Backend:

```powershell
.\mvnw.cmd test
```

The project currently has **174 automated tests**, with all passing.

Frontend:

```powershell
cd frontend
npm run lint
npm run build
```

## CORS Configuration

Allowed origins come from the `app.cors.allowed-origins` setting. Locally this defaults to `http://localhost:3000` and `http://localhost:5173`. In production, set `CORS_ALLOWED_ORIGINS` to the exact frontend URL.

## Deployment

| Part | Host | Notes |
|---|---|---|
| Frontend | Vercel | Root directory `frontend`. Set `VITE_API_BASE_URL` to `https://<backend-host>/api`. |
| Backend | Render (Docker) | Uses the `Dockerfile` in the repo root and the `prod` profile. |
| Database | Neon PostgreSQL | Empty database; Flyway applies the first migration. |

Backend environment variables: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, and optionally `APP_TIMEZONE`.

See [DEPLOYMENT.md](DEPLOYMENT.md) for the full checklist.

## Future Improvements

- Documents page: upload resumes and PDFs per application or interview.
- Password reset and account deletion.
- Email reminders for follow-ups and interviews.

## Author

Built by [Sneha](https://github.com/codesbysneha) as a personal full-stack project to strengthen Java, Spring Boot, React, REST API, security and deployment skills.
