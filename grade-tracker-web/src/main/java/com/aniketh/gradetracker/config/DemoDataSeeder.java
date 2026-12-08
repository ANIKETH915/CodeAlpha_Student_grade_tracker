package com.aniketh.gradetracker.config;

import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.StudentService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Adds realistic demonstration data only when the "demo" Spring profile is active.
 *
 * Normal run:
 * mvn -f grade-tracker-web/pom.xml spring-boot:run
 *
 * Demo run:
 * mvn -f grade-tracker-web/pom.xml spring-boot:run
 *     -Dspring-boot.run.profiles=demo
 *
 * Existing databases are never changed. Data is inserted only when the
 * students table is completely empty.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private final StudentService studentService;
    private final GradeService gradeService;

    public DemoDataSeeder(
            StudentService studentService,
            GradeService gradeService) {

        this.studentService = studentService;
        this.gradeService = gradeService;
    }

    @Override
    public void run(String... args) {
        if (studentService.count() > 0) {
            System.out.println(
                    "Demo data skipped because the database already contains students.");
            return;
        }

        createStudents();
        createGrades();

        System.out.println(
                "Demo data created successfully: 8 students with subject marks.");
    }

    private void createStudents() {
        studentService.create("CS101", "Aarav Sharma");
        studentService.create("CS102", "Ananya Rao");
        studentService.create("CS103", "Rohan Kumar");
        studentService.create("CS104", "Meera Patel");
        studentService.create("CS105", "Vikram Singh");
        studentService.create("CS106", "Sneha Joshi");
        studentService.create("CS107", "Aditya Verma");
        studentService.create("CS108", "Kavya Nair");
    }

    private void createGrades() {
        // Aarav Sharma: excellent performance
        addCompleteResult(
                "CS101",
                96.0,
                93.0,
                91.0,
                95.0,
                98.0
        );

        // Ananya Rao: strong all-round performance
        addCompleteResult(
                "CS102",
                90.0,
                88.0,
                94.0,
                86.0,
                92.0
        );

        // Rohan Kumar: good performance
        addCompleteResult(
                "CS103",
                82.0,
                79.0,
                85.0,
                77.0,
                89.0
        );

        // Meera Patel: above-average performance
        addCompleteResult(
                "CS104",
                76.0,
                81.0,
                73.0,
                78.0,
                84.0
        );

        // Vikram Singh: average performance
        addCompleteResult(
                "CS105",
                67.0,
                72.0,
                65.0,
                70.0,
                74.0
        );

        // Sneha Joshi: pass with room for improvement
        addCompleteResult(
                "CS106",
                58.0,
                62.0,
                55.0,
                60.0,
                64.0
        );

        // Aditya Verma: mixed result with overall pass
        addCompleteResult(
                "CS107",
                48.0,
                52.0,
                46.0,
                55.0,
                50.0
        );

        // Kavya Nair: at-risk student
        addCompleteResult(
                "CS108",
                35.0,
                42.0,
                38.0,
                31.0,
                45.0
        );
    }

    private void addCompleteResult(
            String studentId,
            double mathematics,
            double science,
            double english,
            double history,
            double computer) {

        gradeService.saveMark(
                studentId,
                "Mathematics",
                Double.toString(mathematics)
        );

        gradeService.saveMark(
                studentId,
                "Science",
                Double.toString(science)
        );

        gradeService.saveMark(
                studentId,
                "English",
                Double.toString(english)
        );

        gradeService.saveMark(
                studentId,
                "History",
                Double.toString(history)
        );

        gradeService.saveMark(
                studentId,
                "Computer",
                Double.toString(computer)
        );
    }
}
