# Student Grade Tracker v1.0 — Release Notes

**Release title:** Student Grade Tracker v1.0  
**Version:** 1.0.0  
**Repository:** https://github.com/ANIKETH915/StudentGradeTracker

---

## New Features

- Full student CRUD with MySQL persistence via JDBC
- Dynamic subject management (add / rename / reorder / delete)
- Analytics dashboard with grade distribution and subject performance charts
- Instant search by student ID, name, or grade
- CSV import with professional summary (imported / skipped / invalid / time)
- CSV export and automatic Documents-folder backups
- PDF report card generation
- Dark / light theme, Settings hub, and Help center
- Collapsible student quick list and recent students on the dashboard

## Improvements

- Database credentials externalized to `database.properties` (not stored in source)
- Safer JDBC connection cleanup in transactional DAO / service paths
- Delete confirmation dialogs before removing students
- User-friendly default paths under `Documents/Student Grade Tracker/`
- Professional README, MIT license, and GitHub-oriented project layout

## Bug Fixes

- Prevented connection leaks when resetting `autoCommit` fails
- Removed reliance on hardcoded JDBC passwords in Java source
- Consolidated CSV utilities and cleaned build artifacts from version control

## Deployment Notes

1. Install **MySQL 8+** and create/configure `database.properties` from `database.properties.example`.
2. Place `database.properties` in the application working directory (project root or beside the JAR).
3. Windows users: install from **StudentGradeTracker-Setup.exe** (GitHub Releases) when available.
4. Developers: run `StudentGradeTracker.jar` with `mysql-connector-j-8.4.0.jar` on the classpath (see README).
5. Do **not** commit real database passwords.

## Artifacts

| File | Purpose |
|------|---------|
| `StudentGradeTracker.jar` | Runnable application JAR |
| `mysql-connector-j-8.4.0.jar` | MySQL JDBC driver (shipped under `lib/` / next to JAR) |
| `StudentGradeTracker-Setup.exe` | Windows installer (when built with `jpackage`) |
