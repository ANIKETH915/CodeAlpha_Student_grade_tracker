# CodeAlpha Student Grade Tracker

Professional **Java Swing + JDBC/MySQL** desktop application for managing student grades.

**CodeAlpha Java Programming Internship — Task 1**

---

## Project Description

Student Grade Tracker is a resume-ready desktop app that stores students, subject marks, and computed results in a normalized MySQL database. The UI is a modern dashboard with live search, analytics charts (Java2D), CSV import/export, printing, and PDF report cards — built with **Core Java only** (no Spring, Hibernate, or JavaFX).

---

## Features

- Add / Update / Delete students (MySQL via JDBC `PreparedStatement`)
- Auto-calculate total, average, percentage, highest/lowest, grade, pass/fail, rank
- Live search by ID or name; filter by grade and Pass/Fail
- Sort by Name, Percentage, Average, Highest/Lowest Marks
- Dashboard analytics: class average, top/bottom performers, grade doughnut chart, subject averages
- Export / Import CSV, Save, Backup
- Print report card + Save PDF (pure Java, no PDF libraries)
- Dark / Light mode, keyboard shortcuts, tooltips
- Confirmation, success, and error dialogs

---

## Screenshots

> Placeholder — add screenshots after running locally:
>
> `docs/screenshots/dashboard-light.png`
> `docs/screenshots/dashboard-dark.png`

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| UI | Java Swing |
| Language | Java 17+ |
| Database | MySQL 8+ |
| Access | JDBC |
| Architecture | MVC (model / dao / service / ui) |

---

## Database Setup

1. Install **MySQL 8+** and start the service.
2. Open MySQL Workbench or CLI.
3. Run the schema script:

```bash
mysql -u root -p < database/database.sql
```

Or in MySQL Workbench: **File → Run SQL Script →** `database/database.sql`

This creates:

- Database: `student_grade_tracker`
- Tables: `students`, `subjects`, `student_marks`, `student_results`
- Foreign keys with `ON DELETE CASCADE`
- Indexes + sample data

---

## Configure JDBC

Edit credentials in one place:

`src/util/Constants.java`

```java
public static final String DB_USER = "root";
public static final String DB_PASSWORD = "your_password";
```

Default URL:

`jdbc:mysql://localhost:3306/student_grade_tracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`

---

## How To Run

### IntelliJ IDEA

1. Open the project folder.
2. Ensure `src` is a Sources Root.
3. Confirm `lib/mysql-connector-j-8.4.0.jar` is on the module classpath (already in `.iml`).
4. Import `database/database.sql`.
5. Set DB password in `Constants.java`.
6. Run `Main.java`.

### Command Line

```bash
javac -encoding UTF-8 -cp "lib/mysql-connector-j-8.4.0.jar" -d out ^
  src/Main.java src/model/*.java src/dao/*.java src/db/*.java ^
  src/service/*.java src/util/*.java src/ui/*.java

java -cp "out;lib/mysql-connector-j-8.4.0.jar" Main
```

(On macOS/Linux use `:` instead of `;` in `-cp`.)

---

## Folder Structure

```
Student_grade_tracker/
├── database/
│   └── database.sql
├── database.sql
├── lib/
│   └── mysql-connector-j-8.4.0.jar
├── src/
│   ├── Main.java
│   ├── model/          Student, Subject, Result
│   ├── dao/            StudentDAO, SubjectDAO, ResultDAO
│   ├── db/             DatabaseConnection
│   ├── service/        StudentService
│   ├── util/           Constants, GradeCalculator, InputValidator,
│   │                   CSVExporter, CSVImporter
│   └── ui/             MainFrame, DashboardPanel, StudentFormPanel,
│                       StudentTablePanel, AnalyticsPanel, StatisticsPanel,
│                       AppTheme, RoundedButton, StudentTableModel, UiCards
└── README.md
```

---

## Keyboard Shortcuts

| Shortcut | Action |
|----------|--------|
| Ctrl+S | Save CSV |
| Ctrl+E | Export CSV |
| Ctrl+P | Print report card |
| Ctrl+F | Focus search |
| F5 | Refresh |
| Del | Delete selected |

---

## Future Improvements

- User authentication / roles (Admin, Teacher)
- Chart export images
- Multi-class / semester support
- REST API companion service
- Unit tests with an embedded test database

---

## License / Credit

Built for the [CodeAlpha](https://www.codealpha.tech) Java Programming Internship.
