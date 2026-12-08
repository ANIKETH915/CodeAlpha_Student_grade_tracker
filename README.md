# Student Grade Tracker

A private, multi-user web app for educators and academic teams to manage student records, subject marks, spreadsheet imports, filtered reports, and class analytics.

Live demo: https://grade-tracker-web.onrender.com

## Features

- **Private accounts** — registration, sign-in (`BCrypt`), per-account data isolation, and login rate limiting
- **Dashboard & analytics** — class overview, pass-rate ring, grade distribution, tie-aware leaderboard, and subject stats
- **Students & bulk management** — search, multi-filter (grade, status, percentage, subject marks), add/edit/delete, and bulk delete
- **Grades workspace** — student selector, profile badges, live stats, unentered-subject chips, and mark editing/bulk delete
- **Import & filtered export** — CSV/Excel (`.csv`, `.xlsx`) preview import plus custom-filtered Excel and CSV exports
- **Settings & theme** — custom subject list management, sample data seeding, data reset, and light/dark mode

Passwords are never stored in plain text. All data is private per account.

## Tech Stack

- **Language & Backend:** Java 17, Spring Boot 3.3.5
- **UI:** Vaadin 24.5.5
- **Database:** PostgreSQL (Neon) in production, H2 locally
- **Deployment:** Docker, Render

## Run Locally

1. Clone the repository
2. `cd grade-tracker-web`
3. `mvn spring-boot:run`
4. Open `http://localhost:8080`

## Production Environment Variables

- `SPRING_PROFILES_ACTIVE=prod`
- `JDBC_DATABASE_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
