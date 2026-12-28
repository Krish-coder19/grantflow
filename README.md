# GrantFlow

> A web application for administering institutional seed grants—from publishing a call for proposals to final reporting and fund utilisation.

Built for the CS314 Software Development Laboratory at LNMIIT (Team T084), GrantFlow pairs a React single-page application with a secure Spring Boot REST API and MySQL persistence.

## Highlights

- Role-based workflows for applicants, mentors, reviewers, grant administrators, finance officers, and institute management
- Grant-call creation, eligibility rules, evaluation criteria, and application submission
- Reviewer assignment, scoring, consolidated feedback, and funding decisions
- Fund pools, allocations, disbursements, utilisation records, and progress tracking
- Document uploads, notifications, reminders, audit logs, and final reports
- JWT authentication, OpenAPI/Swagger documentation, validation, and seeded demo data

## Architecture

```mermaid
flowchart LR
    UI[React + Vite frontend] -->|REST / JWT| API[Spring Boot API]
    API --> DB[(MySQL)]
    API --> Files[Local document storage]
```

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | React 18, Vite, React Router, Axios |
| Backend | Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA |
| Database | MySQL 8 |
| API docs | OpenAPI / Swagger UI |
| Tests | JUnit 5, MockMvc |

## Getting started

### Prerequisites

- JDK 21 or newer
- Maven 3.9+
- Node.js 18+ and npm
- MySQL 8 running locally

### 1. Start the API

```bash
cd backend

# Override these if your local MySQL setup differs.
export DB_USERNAME=root
export DB_PASSWORD=your-password

mvn spring-boot:run
```

The API runs at `http://localhost:8080`. On first start, it creates the `grantflow` database and schema and loads demo data. Explore the endpoints at [Swagger UI](http://localhost:8080/swagger-ui.html).

### 2. Start the web app

In another terminal:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

## Demo access

Demo accounts are seeded by default. All use the password **`Grant@123`** and are strictly for local development.

| Role | Email |
| --- | --- |
| Faculty applicant | `anita.sharma@lnmiit.ac.in` |
| Student applicant | `student@lnmiit.ac.in` |
| Faculty mentor | `mentor@lnmiit.ac.in` |
| Reviewer | `reviewer1@lnmiit.ac.in` or `reviewer2@lnmiit.ac.in` |
| Grant administrator | `admin@lnmiit.ac.in` |
| Finance officer | `finance@lnmiit.ac.in` |
| Institute management | `dean@lnmiit.ac.in` |

## Configuration

Configure the backend with environment variables. Development defaults are provided for convenience only; always supply strong, private values in a deployed environment.

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | Local `grantflow` MySQL URL | JDBC connection URL |
| `DB_USERNAME` | `root` | Database user |
| `DB_PASSWORD` | `root` | Database password |
| `JWT_SECRET` | Development-only value | Token signing secret; use at least 32 characters |
| `CORS_ORIGINS` | Vite local URLs | Comma-separated permitted frontend origins |
| `STORAGE_DIR` | `./uploads` | Directory for uploaded documents |
| `SEED_DEMO_DATA` | `true` | Seed an empty database with demo data |
| `DDL_AUTO` | `update` | Hibernate schema mode; use `validate` in production |

### Email notifications (SMTP)

In-app notifications are always created. To additionally email every workflow notification after
its database change succeeds, set the following before starting the backend:

```bash
export EMAIL_ENABLED=true
export SMTP_HOST=smtp.example.com
export SMTP_PORT=587
export SMTP_USERNAME=your-smtp-username
export SMTP_PASSWORD=your-smtp-password
export SMTP_FROM=no-reply@example.com
export SMTP_STARTTLS=true
export APP_URL=http://localhost:5173
```

Credentials are never stored in the repository. For Gmail, use an app password rather than your
normal account password; for production, use a transactional email provider and set `APP_URL` to
the public frontend address.

To reset local demo data, drop the `grantflow` database and restart the API.

## Quality checks

Run the backend test suite:

```bash
cd backend
mvn test
```

Create a production frontend bundle:

```bash
cd frontend
npm run build
```

## Project layout

```text
.
├── backend/       Spring Boot REST API, domain model, security, and tests
├── frontend/      React/Vite web application
└── docs/          Design traceability and MySQL reference schema
```

See [docs/DESIGN_MAPPING.md](docs/DESIGN_MAPPING.md) for traceability from assignment requirements and business rules to the implementation.

## License

Released under the [MIT License](LICENSE). This repository is an academic project; do not use the included demo credentials or development configuration in production.
