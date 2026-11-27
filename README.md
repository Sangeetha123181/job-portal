# TalentBridge

TalentBridge is a full-stack job marketplace built with **Spring Boot 3, Java 21, Spring Security, React, Vite, and PostgreSQL**. Candidates can search and filter roles, upload a PDF resume, apply, and track application progress. Employers can publish and close jobs, review applicants, download resumes, and update application statuses.

## Features

- Candidate and employer registration with BCrypt password hashing and signed, expiring JWT sessions.
- Search across title, company, description, and category; filter by location, category, employment type, work mode, salary range, and paginated results.
- Employer-owned job creation, editing, listing, and closing.
- Candidate job applications with optional cover letters and PDF resumes (10 MB maximum).
- Candidate application tracking and employer applicant pipeline/status updates.
- Private resume downloads authorized for the applying candidate and the employer who owns the job.
- PostgreSQL schema managed by Flyway; H2-backed end-to-end marketplace tests.
- Docker Compose for local development and a Render Blueprint for a persistent hosted app.
- GitHub Actions CI builds the React frontend and tests/packages the Spring Boot backend.

## Run locally with Docker

Install Docker Desktop, then from the repository root run:

```powershell
docker compose up --build
```

Open [http://localhost:8080](http://localhost:8080). The compose file creates PostgreSQL, the app, and a local uploads folder. Local compose credentials are for development only; never reuse them in production.

Stop the containers with `Ctrl+C`, then run `docker compose down`. To preserve the database for another run, do not remove the `postgres_data` volume.

## Run without Docker

You need Java 21, Maven 3.9+, Node.js 22+, and PostgreSQL 16+.

1. Create a database and user, then copy `.env.example` to `.env` and set your database values and a random `JWT_SECRET` (at least 32 characters). Spring Boot does not load `.env` automatically; export those values in your terminal or configure them in your IDE run profile.
2. Start the backend from the repository root:

   ```powershell
   mvn spring-boot:run
   ```

3. In a second terminal:

   ```powershell
   Set-Location frontend
   npm install
   npm run dev
   ```

4. Open [http://localhost:5173](http://localhost:5173). Vite proxies `/api` requests to Spring Boot on port 8080.

Flyway applies `backend/src/main/resources/db/migration` on startup.

## Deploy the complete application

GitHub Pages only hosts static files, so it cannot run this application's Spring API, PostgreSQL database, or private resume storage. The included `render.yaml` describes the complete app on Render: one Docker web service, PostgreSQL, an automatically generated JWT secret, and a persistent disk for PDF resumes.

1. Push this repository to your GitHub account.
2. Sign in to Render and choose **New → Blueprint**; connect your GitHub account and select this repository.
3. Review the Blueprint resources and pricing, then create the resources.
4. Wait for the Docker build and database migrations to finish. Render shows the public app URL on the service page.

**Hosting cost note:** the Blueprint deliberately uses a persistent disk so resume uploads survive deployments. Render's persistent disks require a paid web-service plan, and its PostgreSQL plan also has a cost. Review current prices and retention policies before creating resources. Uploaded resumes are stored on that disk; back up files and database together.

## API overview

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Create candidate or employer account |
| `POST` | `/api/auth/login` | Public | Sign in and receive a JWT |
| `GET` | `/api/jobs` | Public | Search and filter published jobs |
| `GET` | `/api/jobs/{id}` | Public | View a published job |
| `POST` | `/api/jobs` | Employer | Publish a job |
| `GET` | `/api/jobs/mine` | Employer | List the employer's jobs |
| `PUT` / `DELETE` | `/api/jobs/{id}` | Owning employer | Edit or close a job |
| `POST` | `/api/jobs/{id}/applications` | Candidate | Apply with PDF resume |
| `GET` | `/api/applications/mine` | Candidate | Track applications |
| `GET` | `/api/jobs/{id}/applications` | Owning employer | Review applicants |
| `PATCH` | `/api/employer/applications/{id}/status` | Owning employer | Update application status |

Search query parameters include `q`, `location`, `category`, `employmentType`, `workMode`, `minSalary`, `maxSalary`, `page`, and `size`.

## Important security and privacy notes

This is a portfolio/demo foundation, not a production-ready hiring or HR system. Resume files can contain highly sensitive personal data. Before real use, add legal/privacy review, explicit consent and retention/deletion policies, malware scanning, rate limiting and abuse controls, operational monitoring, backup/recovery procedures, and a security assessment. Keep `JWT_SECRET` unique and private; never commit production credentials. Resume endpoints require authentication and enforce candidate/employer ownership; raw upload storage is not publicly served.
