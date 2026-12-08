# Student Grade Tracker (Web)

A full-stack Java web app to manage students, record subject-wise marks, and see results, rankings and class analytics. Built entirely in Java: Spring Boot backend, Vaadin for the UI (no separate HTML/JS/React frontend).

Live demo: add your Render URL here after deploying

## Features

- Dashboard — total students, pass rate, class average, grade distribution, top performer
- Students — add, edit (name only), delete, search by ID or name
- Grades — add or update a subject mark per student, edit/delete individual marks, auto-calculated total, percentage, grade and status
- Leaderboard — students ranked by percentage, tie-aware ranking (same percentage = same rank)
- Subject analytics — average marks per subject across the whole class
- Student profile — one student's full mark history in one view
- Dark / light theme (Vaadin Lumo)
- Input validation — same rules as the original desktop version (student ID format, name format, marks 0-100)

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Java 17 |
| Backend | Spring Boot 3.3.5 |
| UI | Vaadin 24.5.5 (Flow, pure Java, no JS/HTML written by hand) |
| Data access | Spring Data JPA (Hibernate) |
| Database (local) | H2 (file-based) |
| Database (live) | PostgreSQL (Neon) |
| Build | Maven |
| Deployment | Docker, Render |

## Project structure

```text
grade-tracker-web/
├── src/main/java/com/aniketh/gradetracker/
│   ├── model/        Student, Grade (JPA entities)
│   ├── repository/   StudentRepository, GradeRepository
│   ├── service/      StudentService, GradeService, GradeCalculator, InputValidator
│   ├── views/        Dashboard, Students, Grades, Leaderboard, Subject Analytics, Student Profile
│   └── config/       DemoDataSeeder (optional sample data)
├── src/main/resources/
│   ├── application.properties       local (H2)
│   └── application-prod.properties  live (PostgreSQL)
├── Dockerfile
└── pom.xml
```

## Run locally

Requires JDK 17+ and Maven.

```bash
cd grade-tracker-web
mvn spring-boot:run
```

First run downloads Vaadin's frontend tooling and can take 2-5 minutes. The app opens automatically at http://localhost:8080. Data is stored in `grade-tracker-web/data/` (H2 file), ignored by Git.

To start with sample data:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

## Deployment

The app ships with a multi-stage Dockerfile (Maven + Vaadin production build, then a slim JRE runtime image). It reads `SPRING_PROFILES_ACTIVE=prod` and connects to PostgreSQL using the environment variables:

- `JDBC_DATABASE_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

Deployed on [Render](https://render.com/) (free web service) with [Neon](https://neon.tech/) (free PostgreSQL).

## Why a web rewrite

This started as a Java Swing + SQLite desktop app (CRUD, CSV/JSON import, dashboard charts, dark mode). The web version keeps the same validation rules and grading logic, ported to Spring Boot services, and adds a browser UI, multi-user access and a live deployment, while staying 100% Java.

## License

MIT
