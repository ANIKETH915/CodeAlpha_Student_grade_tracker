package util;

import model.Student;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Imports students from CSV (studentId, name, 5 subject marks).
 */
public final class CSVImporter {

    private CSVImporter() {
    }

    public static List<Student> importStudents(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path);
        }
        List<Student> loaded = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header
            if (line == null) {
                throw new IOException("CSV file is empty.");
            }
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                loaded.add(parseLine(line));
            }
        }
        return loaded;
    }

    private static Student parseLine(String line) {
        String[] parts = splitCsv(line);
        if (parts.length < 7) {
            throw new IllegalArgumentException("Invalid CSV row (need id, name, 5 marks): " + line);
        }
        String id = parts[0].trim();
        String name = parts[1].trim();
        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);
        String[] rawMarks = new String[Constants.SUBJECT_COUNT];
        System.arraycopy(parts, 2, rawMarks, 0, Constants.SUBJECT_COUNT);
        double[] marks = InputValidator.parseMarks(rawMarks);
        return new Student(id, name, marks);
    }

    private static String[] splitCsv(String line) {
        ArrayList<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        tokens.add(current.toString());
        return tokens.toArray(new String[0]);
    }
}
