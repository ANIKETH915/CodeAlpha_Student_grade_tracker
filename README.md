# CodeAlpha_StudentGradeTracker

**CodeAlpha Java Programming Internship — Task 1: Student Grade Tracker**

Premium **Java Swing** desktop dashboard to manage student grades. In-memory `ArrayList` storage with CSV save/load — no database, no external libraries.

## Highlights

- Modern dashboard UI (light / dark mode)
- Add, update, delete, search, filter, and sort students
- Auto total, average, percentage, grade, pass/fail, and class rank
- Student details card with avatar, badges, and subject progress bars
- Analytics: class stats, grade doughnut chart (Java2D), top/bottom performers
- Export / Import CSV, Save / Load, Backup, Print report card
- Live search, keyboard shortcuts, tooltips

## Run

**IntelliJ IDEA:** open project → run `Main.java`

```bash
javac -d out src/Main.java src/model/*.java src/service/*.java src/ui/*.java
java -cp out Main
```

## Shortcuts

| Key | Action |
|-----|--------|
| Ctrl+S | Save |
| Ctrl+O | Load |
| Ctrl+E | Export |
| Ctrl+P | Print report card |
| Ctrl+F | Focus search |
| F5 | Refresh |
| Del | Delete selected |

## Structure

```
src/
├── Main.java
├── model/Student.java, GradeCalculator.java
├── service/GradeTrackerService.java
└── ui/AppTheme.java, GradeTrackerFrame.java, RoundedButton.java, StudentTableModel.java
```

*Internship project for [CodeAlpha](https://www.codealpha.tech)*
