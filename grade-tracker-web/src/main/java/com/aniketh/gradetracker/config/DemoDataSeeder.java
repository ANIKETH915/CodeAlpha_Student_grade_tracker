package com.aniketh.gradetracker.config;

import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.StudentService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sample data for the LOGGED-IN user only.
 *
 * This used to run automatically at startup, which no longer makes sense:
 * at startup there is no logged-in user, and every student must belong to one.
 * Instead, seedForCurrentUser() is called on demand, from a button such as
 * "Load sample data" in Settings, and only fills the CURRENT account.
 */
@Service
@Transactional
public class DemoDataSeeder {

    /** Result of one seeding attempt. */
    public record SeedResult(boolean seeded, int studentsCreated) {
    }

    private record Seed(String studentId, String studentName, double[] marks) {
    }

    // Marks are in the same order as GradeService.DEFAULT_SUBJECTS:
    // Mathematics, Science, English, History, Computer
    private static final Seed[] SAMPLE_STUDENTS = {
            new Seed("CS101", "Aarav Sharma", new double[]{92, 88, 79, 85, 95}),
            new Seed("CS102", "Ananya Rao", new double[]{76, 82, 88, 70, 91}),
            new Seed("CS103", "Rohan Kumar", new double[]{55, 60, 48, 52, 58}),
            new Seed("CS104", "Meera Patel", new double[]{30, 32, 28, 35, 25}),
            new Seed("CS105", "Vikram Singh", new double[]{81, 77, 85, 80, 90}),
            new Seed("CS106", "Sneha Joshi", new double[]{65, 70, 68, 72, 75}),
            new Seed("CS107", "Aditya Verma", new double[]{90, 85, 92, 88, 94}),
            new Seed("CS108", "Kavya Nair", new double[]{50, 55, 60, 58, 52})
    };

    private final StudentService studentService;
    private final GradeService gradeService;

    public DemoDataSeeder(StudentService studentService, GradeService gradeService) {
        this.studentService = studentService;
        this.gradeService = gradeService;
    }

    /**
     * Adds 8 sample students with marks for the current user, but only if this
     * user has no students yet. Safe to call more than once; it will simply do
     * nothing on later calls once the user has any student of their own.
     */
    public SeedResult seedForCurrentUser() {
        if (studentService.count() > 0) {
            return new SeedResult(false, 0);
        }

        List<String> subjects = GradeService.DEFAULT_SUBJECTS;

        for (Seed seed : SAMPLE_STUDENTS) {
            studentService.create(seed.studentId(), seed.studentName());

            double[] marks = seed.marks();
            for (int i = 0; i < subjects.size() && i < marks.length; i++) {
                gradeService.saveMark(seed.studentId(), subjects.get(i), marks[i]);
            }
        }

        return new SeedResult(true, SAMPLE_STUDENTS.length);
    }
}
