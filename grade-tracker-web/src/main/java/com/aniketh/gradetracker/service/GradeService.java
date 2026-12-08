package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.repository.GradeRepository;
import com.aniketh.gradetracker.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Marks, results, ranks, dashboard numbers and subject-level analytics
 * for the LOGGED-IN user only.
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
    private final CurrentUserService currentUserService;
    private final SubjectService subjectService;

    public GradeService(
            GradeRepository gradeRepository,
            StudentRepository studentRepository,
            CurrentUserService currentUserService,
            SubjectService subjectService) {
        this.gradeRepository = gradeRepository;
        this.studentRepository = studentRepository;
        this.currentUserService = currentUserService;
        this.subjectService = subjectService;
    }

    // ------------------------------------------------------------------
    // Marks
    // ------------------------------------------------------------------

    /** All marks of one student of the logged-in user, sorted by subject name. */
    @Transactional(readOnly = true)
    public List<Grade> findByStudent(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return List.of();
        }
        List<Grade> grades = new ArrayList<>(
                gradeRepository.findByStudent_OwnerAndStudent_StudentIdIgnoreCase(
                        currentUser(), studentId.trim()));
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

        AppUser owner = currentUser();
        Student student = requireStudent(owner, studentId);
        subject = subject.trim();

        Grade grade = gradeRepository
                .findByStudent_OwnerAndStudent_StudentIdIgnoreCaseAndSubjectNameIgnoreCase(
                        owner, student.getStudentId(), subject)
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

    /** Change only the marks of an existing row (must belong to this user). */
    public Grade updateMark(Long gradeId, String rawMark) {
        Grade grade = requireOwnedGrade(gradeId);
        grade.setMarks(InputValidator.parseMark(rawMark, grade.getSubjectName()));
        return gradeRepository.save(grade);
    }

    public void deleteGrade(Long gradeId) {
        Grade grade = requireOwnedGrade(gradeId);
        gradeRepository.delete(grade);
    }

    /** Bulk-deletes marks owned by the logged-in user inside one transaction. */
    public int deleteMarks(Collection<Long> gradeIds) {
        if (gradeIds == null || gradeIds.isEmpty()) {
            return 0;
        }

        AppUser owner = currentUser();
        List<Long> cleanIds = gradeIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (cleanIds.isEmpty()) {
            return 0;
        }

        int totalDeleted = 0;
        for (int start = 0; start < cleanIds.size(); start += 500) {
            int end = Math.min(start + 500, cleanIds.size());
            totalDeleted += gradeRepository.deleteByIdInAndOwner(
                    cleanIds.subList(start, end), owner);
        }
        return totalDeleted;
    }

    /** Subject dropdown: this user's own list from Settings (may seed defaults on first access). */
    @Transactional
    public List<String> subjectNames() {
        return subjectService.subjectNamesForCurrentUser();
    }

    // ------------------------------------------------------------------
    // Results and ranks
    // ------------------------------------------------------------------

    /** Every student of the logged-in user with result and rank, sorted by student ID. */
    @Transactional(readOnly = true)
    public List<StudentResult> getAllResults() {
        AppUser owner = currentUser();
        List<Student> students = studentRepository.findAllByOwnerOrderByStudentIdAsc(owner);
        return buildAll(students, gradeRepository.findAllByStudent_Owner(owner));
    }

    /** One student's result. The rank is the rank among all of this user's students. */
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

    /**
     * Single-student result without computing class rank (runs in 2 queries).
     */
    @Transactional(readOnly = true)
    public Optional<StudentResult> getResultWithoutRank(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return Optional.empty();
        }
        AppUser owner = currentUser();
        Optional<Student> student = studentRepository
                .findByOwnerAndStudentIdIgnoreCase(owner, studentId.trim());
        if (student.isEmpty()) {
            return Optional.empty();
        }
        List<Grade> grades = findByStudent(student.get().getStudentId());
        return Optional.of(buildResult(student.get(), grades));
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
        AppUser owner = currentUser();
        List<Student> students = studentRepository.findAllByOwnerOrderByStudentIdAsc(owner);
        List<Grade> grades = gradeRepository.findAllByStudent_Owner(owner);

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

    /** One row per subject, sorted by subject name. Empty list if this user has no marks. */
    @Transactional(readOnly = true)
    public List<SubjectStats> getSubjectStats() {
        List<Grade> grades = gradeRepository.findAllByStudent_Owner(currentUser());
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

    private AppUser currentUser() {
        return currentUserService.getCurrentUser();
    }

    private List<StudentResult> buildAll(List<Student> students, List<Grade> grades) {
        Map<String, List<Grade>> byStudent = grades.stream()
                .collect(Collectors.groupingBy(g -> normalizeId(g.getStudent().getStudentId())));

        List<StudentResult> results = new ArrayList<>();
        for (Student s : students) {
            results.add(buildResult(s, byStudent.getOrDefault(normalizeId(s.getStudentId()), List.of())));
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

    // Students with the same percentage share a rank: 1, 1, 3 (sorted once in O(N log N))
    private static List<StudentResult> assignRanks(List<StudentResult> results) {
        List<StudentResult> sortedWithMarks = results.stream()
                .filter(StudentResult::hasMarks)
                .sorted(Comparator.comparingDouble(StudentResult::percentage).reversed())
                .toList();

        Map<String, Integer> rankByStudentId = new HashMap<>();
        int currentRank = 0;
        double prevPercentage = Double.NaN;
        for (int i = 0; i < sortedWithMarks.size(); i++) {
            StudentResult r = sortedWithMarks.get(i);
            if (i == 0 || Double.compare(r.percentage(), prevPercentage) != 0) {
                currentRank = i + 1;
                prevPercentage = r.percentage();
            }
            rankByStudentId.put(normalizeId(r.student().getStudentId()), currentRank);
        }

        List<StudentResult> ranked = new ArrayList<>(results.size());
        for (StudentResult r : results) {
            if (!r.hasMarks()) {
                ranked.add(r);
            } else {
                int rank = rankByStudentId.getOrDefault(
                        normalizeId(r.student().getStudentId()), 0);
                ranked.add(r.withRank(rank));
            }
        }
        return ranked;
    }

    private static String normalizeId(String id) {
        return id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
    }

    private Student requireStudent(AppUser owner, String studentId) {
        String id = studentId == null ? "" : studentId.trim();
        return studentRepository.findByOwnerAndStudentIdIgnoreCase(owner, id)
                .orElseThrow(() -> new IllegalArgumentException("Student " + id + " not found."));
    }

    private Grade requireOwnedGrade(Long gradeId) {
        if (gradeId == null) {
            throw new IllegalArgumentException("Grade not found.");
        }
        return gradeRepository.findByIdAndStudent_Owner(gradeId, currentUser())
                .orElseThrow(() -> new IllegalArgumentException("Grade not found."));
    }

    // "  Computer   Science " becomes "Computer Science"
    private static String cleanSubject(String name) {
        return name == null ? null : name.trim().replaceAll("\\s+", " ");
    }
}
