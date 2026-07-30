# Student Grade Tracker

[![Java](https://img.shields.io/badge/Java-21%2B-007396?style=flat-square&logo=java&logoColor=white)](https://www.oracle.com/java/)
[![UI](https://img.shields.io/badge/GUI-Java%20Swing-ED8B00?style=flat-square)](https://docs.oracle.com/javase/tutorial/uiswing/)
[![Database](https://img.shields.io/badge/Database-SQLite%203-003B57?style=flat-square&logo=sqlite&logoColor=white)](https://www.sqlite.org/)
[![License](https://img.shields.io/badge/License-MIT-green?style=flat-square)](LICENSE)

A modern desktop application built with Java Swing for managing academic records, tracking grade performance, and visualizing student analytics.

Designed as a standalone, offline Student Information System (SIS), the application features embedded SQLite persistence, dynamic analytics dashboards, and interactive visual charts.

---

## Features

* **Records Management**: Full CRUD operations for managing student database records with auto-generated IDs.
* **Automatic Calculations**: Real-time computation of totals, percentage marks, grade bands (A+ through F), pass/fail status, and class rankings.
* **Analytics Dashboard**: Instant insights including class averages, pass/fail ratios, and highest/lowest score benchmarks.
* **Data Visualization**: Custom Java2D anti-aliased doughnut charts visualizing grade distribution.
* **Subject Configuration**: Configurable subject catalogs with progressive progress tracking indicators.
* **Data Portability**: Safe CSV and JSON import/export workflows with duplicate detection and validation summaries.
* **Adaptive Themes**: Integrated dark and light user interface modes, toggled dynamically.
* **Local Persistence**: Embedded SQLite 3 database stored locally, requiring zero external server configuration.

---

## Tech Stack

| Component | Technology | Description |
| :--- | :--- | :--- |
| Language | Java 21+ | Core Java programming language |
| GUI Framework | Java Swing | Custom components and double-buffered graphics |
| Graphics / Charts | Custom Java2D | Vector rendering for doughnut charts and progress bars |
| Database | SQLite 3 | Embedded database via SQLite JDBC driver |
| Data Exchange | JSON / CSV | Custom lightweight parser and serialization helpers |
| Build Tool | Batch Script | Zero-dependency build utility (`build.bat`) |

---

## Project Structure

```text
project-root/
├── .gitignore                          # Git version control rules
├── META-INF/                           # Application packaging manifest
│   └── MANIFEST.MF                     # Defines application entry point
├── Student_Grade_Tracker.jar           # Executable application JAR file
├── build.bat                           # Script to compile and package the application
├── lib/                                # Project dependency libraries
│   └── sqlite-jdbc-3.42.0.0.jar        # SQLite JDBC driver
└── src/                                # Source code (MVC structure)
    ├── Main.java                       # Main entry point
    ├── dao/                            # Data access objects (database query layer)
    │   ├── ResultDAO.java
    │   ├── StudentDAO.java
    │   └── SubjectDAO.java
    ├── db/                             # SQLite setup and connection management
    │   └── SqliteManager.java
    ├── model/                          # Database entity models
    │   ├── Result.java
    │   ├── Student.java
    │   └── Subject.java
    ├── service/                        # Service layer coordinating business rules
    │   ├── StudentService.java
    │   └── SubjectService.java
    ├── storage/                        # Serialization and configuration file I/O
    │   └── JsonUtil.java
    ├── ui/                             # Custom user interface panels and components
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
    └── util/                           # Helper functions, constants, and validation
        ├── AppPreferences.java
        ├── Constants.java
        ├── CsvUtil.java
        ├── GradeCalculator.java
        └── InputValidator.java
```

---

## Installation

### Prerequisites

* Java Development Kit (JDK) 21 or higher installed and added to the system `PATH`.

### Step 1: Clone the repository

```bash
git clone https://github.com/ANIKETH915/StudentGradeTracker.git
cd StudentGradeTracker
```

### Step 2: Run the build script

Execute the build script in the terminal (Command Prompt or PowerShell) to compile and bundle the codebase:

```cmd
build.bat
```

This compiles all Java source files, links the embedded SQLite driver, and creates the executable JAR in the project root.

### Step 3: Launch the executable JAR

Start the application by double-clicking the generated JAR file in the project root, or execute it via terminal:

```bash
java -jar Student_Grade_Tracker.jar
```

---

## Usage Guide

* **Managing Students**: Use the form on the left to add student profiles. Select a row from the central table to edit details or delete records.
* **Search & Filter**: Type any name, ID, status (Pass/Fail), or grade in the top search bar for real-time table filtering.
* **Database Location**: Records are stored locally under `~/StudentGradeTracker/` in the user's home directory.
* **Subject Configuration**: Open Settings to add, remove, rename, or reorder school subjects.
* **Import / Export**: Use Settings to import/export records through CSV or JSON for simple data backup and transfer.
* **Visual Themes**: Toggle between light and dark modes instantly using the header control.

---

## Technical Highlights

* **Offline Operations**: Complete local functionality using SQLite without external database servers.
* **Standard MVC Architecture**: Clean modular separation between the visual UI, service components, database models, and data access layers.
* **Optimized Rendering**: Smooth, double-buffered graphics utilizing custom Java2D calculations for anti-aliasing and responsive styling.
* **Transactional Integrity**: Safety validation on data modifications, automatic schema bootstrap, and transaction handling to prevent data corruption.

---

## Future Roadmap

* **PDF Export**: Generate printable academic report cards and summaries.
* **Authentication**: Integrate secure login options and role management.
* **Cloud Integration**: Enable optional cloud backup and sync capabilities.
* **Attendance Records**: Track student attendance alongside marks.

---

## Author

Developed by [Aniketh Bhat](https://github.com/ANIKETH915).

---

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for more information.
