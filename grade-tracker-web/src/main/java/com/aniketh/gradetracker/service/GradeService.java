package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.repository.GradeRepository;
import com.aniketh.gradetracker.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Marks, results, ranks, dashboard numbers and subject-level analytics.
 * Nothing calculated here is stored in the database: every result is computed
 * fresh from the Grade rows using GradeCalculator.
 * Validation errors are thrown as IllegalArgumentException; the views show the message.
 */
@Service
@Transactional
public class GradeService {

    /** Same 5 default subjects as the Swing version (used as suggestions in the form). */
    public static final List<String> DEFAULT_SUBJECTS =
            List.of("Mathematics", "Science", "English", "History", "Computer");

    /** Same order as the Swing version's Constants.GRADE_ORDER. */
    public static final List<String> GRADE_ORDER =
            List.of("A+", "A", "B+", "B", "C", "D", "F");

    /**
     * Result of one student. A student with no marks has subjectCount 0,
     * grade "-", status "No marks" and rank 0 (not ranked).
     */
    public record StudentResult(
            Student student,
            int subjectCount,
            double total,
            double average,
            double percentage,
            double highest,
            double lowest,
            String grade,
            String status,
            int rank) {

        public boolean hasMarks() {
            return subjectCount > 0;
        }

        public boolean isPass() {
            return hasMarks() && percentage >= GradeCalculator.PASS_PERCENTAGE;
        }

        StudentResult withRank(int newRank) {
            return new StudentResult(student, subjectCount, total, average, percentage,
                    highest, lowest, grade, status, newRank);
        }
    }

    /** Numbers for the dashboard. topPerformer is null when nobody has marks yet. */
    public record DashboardStats(
            long totalStudents,
            long studentsWithMarks,
            long passCount,
            long failCount,
            double classAverage,
            double passRate,
            StudentResult topPerformer,
            Map<String, Long> gradeDistribution,
            Map<String, Double> subjectAverages) {
    }

    /** Numbers for one subject across every student who has a mark in it. */
    public record SubjectStats(
            String subjectName,
            int studentCount,
            double average,
            double highest,
            double lowest,
            long passCount,
            long failCount,
            double passRate,
            Student topScorer,
            double topScore) {
    }

    private final GradeRepository gradeRepository;
    private final StudentRepository studentRepository;

    public GradeService(GradeRepository gradeRepository, StudentRepository studentRepository) {
        this.gradeRepository = gradeRepository;
        this.studentRepository = studentRepository;
    }

    // ------------------------------------------------------------------
    // Marks
    // ------------------------------------------------------------------

    /** All marks of one student, sorted by subject name. */
    @Transactional(readOnly = true)
    public List<Grade> findByStudent(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return List.of();
        }
        List<Grade> grades = new ArrayList<>(gradeRepository.findByStudent_StudentId(studentId.trim()));
        grades.sort(Comparator.comparing(Grade::getSubjectName, String.CASE_INSENSITIVE_ORDER));
        return grades;
    }

    /**
     * Add a mark, or update it if this student already has that subject
     * ("Maths" and "maths" count as the same subject).
     */
    public Grade saveMark(String studentId, String subjectName, String rawMark) {
        String subject = cleanSubject(subjectName);
        InputValidator.validateSubjectName(subject);
        double mark = InputValidator.parseMark(rawMark, subject);

        Student student = requireStudent(studentId);
        subject = canonicalSubject(subject);

        Grade grade = gradeRepository
                .findByStudent_StudentIdAndSubjectNameIgnoreCase(student.getStudentId(), subject)
                .orElseGet(() -> new Grade(student, "", 0.0));
        grade.setSubjectName(subject);
        grade.setMarks(mark);
        return gradeRepository.save(grade);
    }

    /** Same as above, for a number field that already gives a double. */
    public Grade saveMark(String studentId, String subjectName, Double mark) {
        if (mark == null) {
            throw new IllegalArgumentException(cleanSubject(subjectName) + " marks are required.");
        }
        return saveMark(studentId, subjectName, Double.toString(mark));
    }

    /** Change only the marks of an existing row. */
    public Grade updateMark(Long gradeId, String rawMark) {
        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() -> new IllegalArgumentException("Grade not found."));
        grade.setMarks(InputValidator.parseMark(rawMark, grade.getSubjectName()));
        return gradeRepository.save(grade);
    }

    public void deleteGrade(Long gradeId) {
        if (gradeId == null || !gradeRepository.existsById(gradeId)) {
            throw new IllegalArgumentException("Grade not found.");
        }
        gradeRepository.deleteById(gradeId);
    }

    /** Subject dropdown: the 5 defaults first, then any other subject already used. */
    @Transactional(readOnly = true)
    public List<String> subjectNames() {
        Map<String, String> byLowerCase = new LinkedHashMap<>();
        for (String s : DEFAULT_SUBJECTS) {
            byLowerCase.put(s.toLowerCase(), s);
        }
        for (String s : gradeRepository.findDistinctSubjectNames()) {
            byLowerCase.putIfAbsent(s.toLowerCase(), s);
        }
        return new ArrayList<>(byLowerCase.values());
    }

    // ------------------------------------------------------------------
    // Results and ranks
    // ------------------------------------------------------------------

    /** Every student with result and rank, sorted by student ID. */
    @Transactional(readOnly = true)
    public List<StudentResult> getAllResults() {
        List<Student> students = studentRepository.findAll(Sort.by("studentId"));
        return buildAll(students, gradeRepository.findAll());
    }

    /** One student's result. The rank is the rank among all students. */
    @Transactional(readOnly = true)
    public Optional<StudentResult> getResult(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return Optional.empty();
        }
        String id = studentId.trim();
        return getAllResults().stream()
                .filter(r -> r.student().getStudentId().equalsIgnoreCase(id))
                .findFirst();
    }

    /** Ranked students only, best first (for the leaderboard). */
    @Transactional(readOnly = true)
    public List<StudentResult> getRanking() {
        return getAllResults().stream()
                .filter(StudentResult::hasMarks)
                .sorted(Comparator.comparingDouble(StudentResult::percentage).reversed()
                        .thenComparing(r -> r.student().getStudentId(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {
        List<Student> students = studentRepository.findAll(Sort.by("studentId"));
        List<Grade> grades = gradeRepository.findAll();
        List<StudentResult> results = buildAll(students, grades);

        List<StudentResult> withMarks = results.stream().filter(StudentResult::hasMarks).toList();

        long pass = withMarks.stream().filter(StudentResult::isPass).count();
        long fail = withMarks.size() - pass;

        double classAverage = withMarks.stream()
                .mapToDouble(StudentResult::percentage).average().orElse(0.0);
        double passRate = withMarks.isEmpty() ? 0.0 : (pass * 100.0) / withMarks.size();

        StudentResult top = withMarks.stream()
                .max(Comparator.comparingDouble(StudentResult::percentage))
                .orElse(null);

        Map<String, Long> distribution = new LinkedHashMap<>();
        for (String g : GRADE_ORDER) {
            distribution.put(g, 0L);
        }
        for (StudentResult r : withMarks) {
            distribution.merge(r.grade(), 1L, Long::sum);
        }

        Map<String, Double> subjectAverages = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        grades.stream()
                .collect(Collectors.groupingBy(Grade::getSubjectName,
                        Collectors.averagingDouble(Grade::getMarks)))
                .forEach(subjectAverages::put);

        return new DashboardStats(students.size(), withMarks.size(), pass, fail,
                classAverage, passRate, top, distribution, subjectAverages);
    }

    // ------------------------------------------------------------------
    // Subject analytics
    // ------------------------------------------------------------------

    /** One row per subject, sorted by subject name. Empty list if no marks exist anywhere. */
    @Transactional(readOnly = true)
    public List<SubjectStats> getSubjectStats() {
        List<Grade> grades = gradeRepository.findAll();
        if (grades.isEmpty()) {
            return List.of();
        }

        Map<String, List<Grade>> bySubject = grades.stream()
                .collect(Collectors.groupingBy(Grade::getSubjectName, TreeMap::new, Collectors.toList()));

        List<SubjectStats> stats = new ArrayList<>();
        for (Map.Entry<String, List<Grade>> entry : bySubject.entrySet()) {
            List<Grade> subjectGrades = entry.getValue();

            double average = subjectGrades.stream().mapToDouble(Grade::getMarks).average().orElse(0.0);
            double highest = subjectGrades.stream().mapToDouble(Grade::getMarks).max().orElse(0.0);
            double lowest = subjectGrades.stream().mapToDouble(Grade::getMarks).min().orElse(0.0);

            long pass = subjectGrades.stream()
                    .filter(g -> g.getMarks() >= GradeCalculator.PASS_PERCENTAGE).count();
            long fail = subjectGrades.size() - pass;
            double passRate = (pass * 100.0) / subjectGrades.size();

            Grade topGrade = subjectGrades.stream()
                    .max(Comparator.comparingDouble(Grade::getMarks))
                    .orElse(null);

            stats.add(new SubjectStats(
                    entry.getKey(),
                    subjectGrades.size(),
                    average,
                    highest,
                    lowest,
                    pass,
                    fail,
                    passRate,
                    topGrade == null ? null : topGrade.getStudent(),
                    topGrade == null ? 0.0 : topGrade.getMarks()));
        }
        return stats;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private List<StudentResult> buildAll(List<Student> students, List<Grade> grades) {
        Map<String, List<Grade>> byStudent = grades.stream()
                .collect(Collectors.groupingBy(g -> g.getStudent().getStudentId()));

        List<StudentResult> results = new ArrayList<>();
        for (Student s : students) {
            results.add(buildResult(s, byStudent.getOrDefault(s.getStudentId(), List.of())));
        }
        return assignRanks(results);
    }

    private static StudentResult buildResult(Student student, List<Grade> grades) {
        if (grades.isEmpty()) {
            return new StudentResult(student, 0, 0, 0, 0, 0, 0, "-", "No marks", 0);
        }
        double[] marks = grades.stream().mapToDouble(Grade::getMarks).toArray();
        double percentage = GradeCalculator.percentage(marks);
        return new StudentResult(
                student,
                marks.length,
                GradeCalculator.total(marks),
                GradeCalculator.average(marks),
                percentage,
                GradeCalculator.highest(marks),
                GradeCalculator.lowest(marks),
                GradeCalculator.grade(percentage),
                GradeCalculator.status(percentage),
                0);
    }

    // Students with the same percentage share a rank: 1, 1, 3 (like exam results)
    private static List<StudentResult> assignRanks(List<StudentResult> results) {
        List<StudentResult> ranked = new ArrayList<>();
        for (StudentResult r : results) {
            if (!r.hasMarks()) {
                ranked.add(r);
                continue;
            }
            int better = 0;
            for (StudentResult other : results) {
                if (other.hasMarks() && other.percentage() > r.percentage()) {
                    better++;
                }
            }
            ranked.add(r.withRank(better + 1));
        }
        return ranked;
    }

    private Student requireStudent(String studentId) {
        String id = studentId == null ? "" : studentId.trim();
        return studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student " + id + " not found."));
    }

    // "  Computer   Science " becomes "Computer Science"
    private static String cleanSubject(String name) {
        return name == null ? null : name.trim().replaceAll("\\s+", " ");
    }

    // If "Maths" already exists anywhere (or is a default), reuse that exact spelling
    private String canonicalSubject(String cleaned) {
        for (String existing : subjectNames()) {
            if (existing.equalsIgnoreCase(cleaned)) {
                return existing;
            }
        }
        return cleaned;
    }
}
