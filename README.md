# Student Grade Tracker

**Academic Performance Management System**

A professional desktop application for managing student records, subject marks, and academic performance analytics — built with **Java Swing**, **JDBC**, and **MySQL**.

Ideal for portfolios, academic projects, and local school/college grade tracking.

---

## Features

- **Student Management** — Add, update, delete, and browse student records
- **Dynamic Subject Management** — Configure subjects from Settings (add, rename, reorder, delete)
- **Analytics Dashboard** — Class average, pass/fail rates, high/low scorers, and more
- **Grade Distribution Charts** — Visual doughnut chart of grade bands
- **Subject Performance** — Average marks per subject with progress visuals
- **CSV Import** — Load student data with a detailed import summary
- **CSV Export** — Export records and backups to your Documents folder
- **PDF Report Generation** — Generate printable report cards (pure Java)
- **Dark Mode** — Light and dark themes
- **Settings** — General, subjects, theme, database info, import/export, about
- **Help Center** — Getting started, FAQ, and keyboard shortcuts
- **Search & Filter** — Instant search by ID, name, or grade; filter by status

---

## Screenshots

> Add real screenshots under `screenshots/` after running the app locally.

### Dashboard

![Dashboard](screenshots/dashboard.png)

### Student Details

![Student Details](screenshots/student-details.png)

### Analytics

![Analytics](screenshots/analytics.png)

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 21+ (tested on JDK 23) |
| UI | Java Swing (Metal Look & Feel) |
| Database | MySQL 8+ |
| Access | JDBC (`mysql-connector-j`) |
| Charts | Custom Java2D rendering |
| Architecture | MVC (`model` / `dao` / `service` / `ui`) |

> This project uses **Core Java only** — no Spring, Hibernate, JavaFX, JFreeChart, or FlatLaf.

---

## Project Structure

```
StudentGradeTracker/
├── src/
│   ├── Main.java                 # Application entry point
│   ├── db/                       # JDBC connection + schema bootstrap
│   ├── model/                    # Student, Subject, Result
│   ├── dao/                      # Data access (PreparedStatement)
│   ├── service/                  # Business logic facade
│   ├── ui/                       # Swing panels, dialogs, theme
│   └── util/                     # Constants, CSV/PDF helpers, validation
├── database/
│   └── database.sql              # Schema + optional sample data
├── lib/
│   └── mysql-connector-j-8.4.0.jar
├── screenshots/                  # README screenshot placeholders
├── dist/                         # Build output (JAR / installer)
├── database.properties.example   # Template for local DB credentials
├── LICENSE
└── README.md
```

---

## Installation

### 1. Clone the repository

```bash
git clone https://github.com/ANIKETH915/StudentGradeTracker.git
cd StudentGradeTracker
```

### 2. Configure database credentials

Copy the example file and edit it with your MySQL username and password:

```bash
copy database.properties.example database.properties
```

```properties
db.url=jdbc:mysql://localhost:3306/student_grade_tracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=root
db.password=YOUR_PASSWORD_HERE
```

**Never commit `database.properties`** — it is git-ignored.

### 3. Create the database

Start MySQL, then either:

```bash
mysql -u root -p < database/database.sql
```

Or launch the app — it can create an empty schema automatically when the server is reachable.

### 4. Add the JDBC library in your IDE

IntelliJ: **File → Project Structure → Libraries → +** → add `lib/mysql-connector-j-8.4.0.jar`.

---

## How to Build

From the project root (PowerShell or Command Prompt):

```bat
build.bat
```

Or manually:

```bat
mkdir build\classes release\lib
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp lib\mysql-connector-j-8.4.0.jar -d build\classes @sources.txt
jar --create --file release\StudentGradeTracker.jar --manifest META-INF\MANIFEST.MF -C build\classes .
copy /Y lib\mysql-connector-j-8.4.0.jar release\lib\
copy /Y database.properties.example release\database.properties.example
copy /Y database\database.sql release\database.sql
if exist sources.txt del /f /q sources.txt
```

Optional Windows installer (requires JDK `jpackage`):

```bat
build.bat installer
```

Artifacts appear under `release/` (portable build) and `dist/` (installer EXE).

---

## How to Run

### From an IDE

1. Open the project in IntelliJ IDEA (or similar).
2. Ensure `database.properties` exists in the **working directory** (project root).
3. Ensure the MySQL connector is on the classpath.
4. Run `Main`.

### From the JAR

```bat
cd release
copy ..\database.properties .
run.bat
```

Or run:
```bat
java -jar StudentGradeTracker.jar
```

### Windows installer

If you downloaded **StudentGradeTracker-Setup.exe** from [GitHub Releases](https://github.com/ANIKETH915/StudentGradeTracker/releases):

1. Run the installer.
2. Place a valid `database.properties` beside the installed app (or in the working directory used at launch).
3. Ensure MySQL is running.

Developers can use the portable release directory.

---

## Downloads

### Windows

Download the latest **StudentGradeTracker-Setup.exe** from the [GitHub Releases](https://github.com/ANIKETH915/StudentGradeTracker/releases) page. Run the installer and configure `database.properties` beside it.

### Developers

Download the portable release bundle from the [GitHub Releases](https://github.com/ANIKETH915/StudentGradeTracker/releases) page.

To run the JAR, make sure you have:
1. `mysql-connector-j-8.4.0.jar` inside a `lib/` folder next to the JAR.
2. `database.properties` (with your DB credentials) in the same directory.

Run command:
```bash
java -jar StudentGradeTracker.jar
```

---

## Default data folder

CSV save / backup files are written to:

```
Documents/Student Grade Tracker/
```

The folder is created automatically if missing.

---

## Keyboard Shortcuts

| Shortcut | Action |
|----------|--------|
| `Ctrl + S` | Save CSV |
| `Ctrl + F` | Focus search |
| `F5` | Refresh |
| `Delete` | Delete selected student (with confirmation) |
| `Esc` | Close dialog |

---

## Future Improvements

- Optional authentication / multi-user roles
- Attendance tracking (beyond placeholder)
- Cloud backup / sync
- Unit and integration test suite
- Cross-platform installers (macOS / Linux)

---

## License

This project is released under the [MIT License](LICENSE).

---

## Author

**Aniketh**

- GitHub: [ANIKETH915](https://github.com/ANIKETH915)
- Repository: [StudentGradeTracker](https://github.com/ANIKETH915/StudentGradeTracker)

Built with Java Swing | JDBC | MySQL
