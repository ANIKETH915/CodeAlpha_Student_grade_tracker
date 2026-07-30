# Student Grade Tracker

[![Java](https://img.shields.io/badge/Java-21%2B-007396?style=flat-square&logo=java&logoColor=white)](https://www.oracle.com/java/)
[![UI](https://img.shields.io/badge/GUI-Java%20Swing-ED8B00?style=flat-square)](https://docs.oracle.com/javase/tutorial/uiswing/)
[![Database](https://img.shields.io/badge/Database-SQLite%203-003B57?style=flat-square&logo=sqlite&logoColor=white)](https://www.sqlite.org/)
[![Build System](https://img.shields.io/badge/Build-Standard%20Java-4385F4?style=flat-square)](build.bat)
[![License](https://img.shields.io/badge/License-MIT-green?style=flat-square)](LICENSE)

A modern Java Swing desktop application for managing student academic records, calculating grades, and visualizing performance analytics.

Designed as a standalone, enterprise-grade Student Information System (SIS) with embedded SQLite persistence, real-time analytics, and dark/light theme support.

---

## 🌟 Key Features

- 👤 **Student Management** — Add, update, delete, and browse student records with auto-generated IDs.
- 🧮 **Automatic Grade Calculation** — Instant calculation of totals, percentage marks, grade bands (A+, A, B+, B, C, D, F), pass/fail status, and class rankings.
- 📊 **Academic Analytics Dashboard** — Class averages, pass/fail ratios, highest scorer, lowest scorer, and performance benchmarks.
- 📈 **Grade Distribution Charts** — Custom Java2D anti-aliased doughnut charts visualizing grade breakdowns.
- 📚 **Subject Performance** — Dynamic subject-wise progress bars and customizable subject catalogs.
- 📁 **Data Import & Export** — Comprehensive CSV and JSON import/export workflows with automatic duplicate safety and detailed summaries.
- 🎨 **Dark / Light Theme** — Dual-mode UI palette togglable from top navigation or settings.
- 💾 **Embedded Local Storage** — Zero-configuration database using SQLite 3 (`sqlite-jdbc`) stored automatically under `Documents/Student Grade Tracker/`.
- ⚙️ **Settings Hub** — Subject catalog manager, backup location configuration, automatic database backups, and data reset tools.

---

## 💻 Tech Stack

| Layer | Technology | Description |
|---|---|---|
| **Language** | Java 21+ | Modern Core Java (tested on JDK 23) |
| **GUI Framework** | Java Swing | Custom components, Metal Look & Feel, double-buffered graphics |
| **Graphics & Charts** | Custom Java2D | Vector rendering for doughnut charts, avatars, and progress bars |
| **Database** | SQLite 3 | Embedded database via `sqlite-jdbc-3.42.0.0.jar` |
| **Storage Utilities** | Custom JSON Serializer | Native JSON parser/serializer for settings & backup exchange |
| **Build Tool** | Core Java (`javac` + `jar`) | Zero-dependency standalone build script (`build.bat`) |
| **IDE & Version Control** | IntelliJ IDEA, Git, GitHub | Enterprise project configuration |

---

## 📁 Project Structure

```
Student_grade_tracker/
├── .gitignore                          # Git version control ignore rules
├── .idea/                              # IntelliJ IDEA project configuration
│   └── libraries/
│       └── sqlite_jdbc_3_42_0_0.xml   # SQLite JDBC library mapping
├── META-INF/                           # Application Manifest
│   └── MANIFEST.MF                     # Defines Main-Class: Main
├── Student_Grade_Tracker.jar           # Standalone Executable Fat Application JAR
├── Student_grade_tracker.iml           # IntelliJ Module File
├── build.bat                           # Standalone Java compilation & packaging script
├── lib/                                # Project Libraries
│   └── sqlite-jdbc-3.42.0.0.jar        # Xerial SQLite JDBC Driver
└── src/                                # Source Code (MVC Architecture)
    ├── Main.java                       # Application Entry Point
    ├── dao/                            # Data Access Objects (PreparedStatement SQL)
    │   ├── ResultDAO.java
    │   ├── StudentDAO.java
    │   └── SubjectDAO.java
    ├── db/                             # SQLite Database Connection & Schema Bootstrapper
    │   └── SqliteManager.java
    ├── model/                          # Entity Models (Student, Subject, Result)
    │   ├── Result.java
    │   ├── Student.java
    │   └── Subject.java
    ├── service/                        # Business Logic Facade & Calculations
    │   ├── StudentService.java
    │   └── SubjectService.java
    ├── storage/                        # Native JSON Serializer / Parser
    │   └── JsonUtil.java
    ├── ui/                             # Swing Views, Custom Panels, Cards & Charts
    │   ├── AnalyticsPanel.java
    │   ├── AppTheme.java
    │   ├── DashboardPanel.java
    │   ├── DialogSupport.java
    │   ├── MainFrame.java
    │   ├── RoundedButton.java
    │   ├── SettingsDialog.java
    │   ├── StatisticsPanel.java
    │   ├── StudentFormPanel.java
    │   ├── StudentTablePanel.java
    │   ├── SubjectManagementPanel.java
    │   └── UiCards.java
    └── util/                           # Helper Utilities & Constants
        ├── AppPreferences.java
        ├── Constants.java
        ├── CsvUtil.java
        ├── GradeCalculator.java
        └── InputValidator.java
```

---

## 🚀 Installation & Setup

### Prerequisites

- **Java Development Kit (JDK) 21 or higher** installed and added to system `PATH`.

### 1. Clone the Repository

```bash
git clone https://github.com/ANIKETH915/StudentGradeTracker.git
cd StudentGradeTracker
```

### 2. Build the Application

Run the automated build script (PowerShell or Command Prompt):

```bat
build.bat
```

This compiles all Java sources, embeds the SQLite JDBC driver, and packages `Student_Grade_Tracker.jar` directly in the project root directory.

### 3. Run the Executable JAR

Double-click `Student_Grade_Tracker.jar` or launch via terminal:

```bash
java -jar Student_Grade_Tracker.jar
```

---

## 📖 Usage Guide

- **Adding a Student**: Fill in Student ID (or use auto-generated ID), Student Name, and subject marks (0–100) in the left form, then click **Save**.
- **Updating a Record**: Select a student from the center table, modify fields, and click **Update**.
- **Deleting a Student**: Select a record and click **Delete** (requires confirmation).
- **Search & Filtering**: Type any ID, name, or grade (e.g. `A+`, `B`, `Pass`) in the top search bar to filter records instantly.
- **Subject Management**: Open **Settings → Subject Management** to add, rename, reorder, or delete subjects.
- **Import / Export**: Open **Settings → Import / Export** to backup or restore records via CSV or JSON files.
- **Dark Mode**: Click the **Dark / Light** button in the top navigation header to switch themes.

---

## ⭐ Project Highlights

- **Zero External Server Overhead**: Runs as a standalone desktop application with an embedded SQLite database engine.
- **Clean MVC Architecture**: Separates UI views, business services, DAO layers, and database bootstrappers for high maintainability.
- **Modern UI Styling**: Custom double-buffered Java2D rendering for soft-shadow cards, rounded control borders, and animated progress bars.
- **Robust Exception Safety**: Transactional database operations with safe rollback, automatic backup fallbacks, and input validation.

---

## 🔮 Future Improvements

- 📄 **PDF Report Card Generation** — Printable individual report cards with letterheads.
- 🔐 **User Authentication & Roles** — Multi-user login with Administrator and Teacher role permissions.
- ☁️ **Cloud Database Sync** — Optional synchronization with remote cloud storage databases.
- 📅 **Attendance Management** — Integrated student daily attendance tracking and reporting.

---

## 👤 Author

**Aniketh Bhat**
- **GitHub**: [@ANIKETH915](https://github.com/ANIKETH915)
- **Repository**: [StudentGradeTracker](https://github.com/ANIKETH915/StudentGradeTracker)

---

## 📜 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file or use for educational and portfolio purposes.
