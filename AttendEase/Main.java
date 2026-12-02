import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;


public class Main {
    private static final Scanner INPUT = new Scanner(System.in);
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path USERS_FILE = DATA_DIR.resolve("teacher.txt");
    private static final Path STUDENTS_FILE = DATA_DIR.resolve("students.txt");
    private static final Path ATTENDANCE_FILE = DATA_DIR.resolve("attendance.txt");
    private static final int MINIMUM_ATTENDANCE_MINUTES = 30;
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOCKOUT_MILLIS = 60_000L;

    private static final Map<String, Student> students = new LinkedHashMap<>();
    private static final List<AttendanceRecord> records = new ArrayList<>();

    public static void main(String[] args) {
        try {
            Files.createDirectories(DATA_DIR);
            loadStudents();
            loadAttendance();
            System.out.println("==================================");
            System.out.println("          ATTENDEASE");
            System.out.println("   Teacher Attendance Manager");
            System.out.println("==================================");

            if (!Files.exists(USERS_FILE)) {
                createTeacherAccount();
            }

            if (login()) {
                mainMenu();
            } else {
                System.out.println("Unable to sign in. Goodbye.");
            }
        } catch (IOException e) {
            System.out.println("The application could not access its data files. Check folder permissions.");
        } finally {
            INPUT.close();
        }
    }

    // First-run account setup. The password is stored as a salted PBKDF2 hash.
    private static void createTeacherAccount() throws IOException {
        System.out.println("\nFIRST-TIME SETUP");
        System.out.println("Create the teacher account used to access AttendEase.");
        String username = readNonEmpty("Choose a username: ");
        String password;
        while (true) {
            password = readNonEmpty("Choose a password (at least 8 characters): ");
            if (password.length() < 8) {
                System.out.println("Password must contain at least 8 characters.");
                continue;
            }
            String confirm = readNonEmpty("Confirm password: ");
            if (!password.equals(confirm)) {
                System.out.println("Passwords do not match. Try again.");
            } else {
                break;
            }
        }

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltText = Base64.getEncoder().encodeToString(salt);
        String hashText = hashPassword(password, salt);
        Files.write(USERS_FILE, Arrays.asList(username + "|" + saltText + "|" + hashText),
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        System.out.println("Teacher account created successfully. Please sign in.\n");
    }

    private static boolean login() throws IOException {
        String[] account = Files.readAllLines(USERS_FILE, StandardCharsets.UTF_8).stream()
                .filter(line -> !line.trim().isEmpty()).findFirst().orElse("").split("\\|", -1);
        if (account.length != 3) {
            System.out.println("Teacher account data is invalid. Contact your project administrator.");
            return false;
        }

        int failedAttempts = 0;
        long lockedUntil = 0L;
        while (true) {
            long remaining = lockedUntil - System.currentTimeMillis();
            if (remaining > 0) {
                System.out.println("Account temporarily locked. Please wait " + ((remaining + 999) / 1000)
                        + " seconds before trying again.");
                try {
                    Thread.sleep(Math.min(remaining, 1000L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
                continue;
            }

            System.out.println("\nTEACHER LOGIN");
            String username = readNonEmpty("Username: ");
            String password = readNonEmpty("Password: ");
            boolean valid = username.equals(account[0]);
            try {
                byte[] salt = Base64.getDecoder().decode(account[1]);
                String enteredHash = hashPassword(password, salt);
                valid = valid && enteredHash.equals(account[2]);
            } catch (IllegalArgumentException e) {
                System.out.println("Login failed.");
                return false;
            }

            if (valid) {
                System.out.println("\nLogin successful. Welcome, " + account[0] + "!");
                return true;
            }

            failedAttempts++;
            System.out.println("Login failed."); // Generic message: does not reveal which field was wrong.
            if (failedAttempts >= MAX_LOGIN_ATTEMPTS) {
                failedAttempts = 0;
                lockedUntil = System.currentTimeMillis() + LOCKOUT_MILLIS;
                System.out.println("Too many failed attempts. The account is locked for 60 seconds.");
            }
        }
    }

    private static String hashPassword(String password, byte[] salt) {
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120_000, 256);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Password protection is unavailable.", e);
        }
    }

    private static void mainMenu() {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n========== MAIN MENU ==========");
            System.out.println("1. Manage students");
            System.out.println("2. Record attendance");
            System.out.println("3. View attendance");
            System.out.println("4. Attendance summary");
            System.out.println("5. Logout");
            System.out.println("6. Exit");
            int choice = readMenuChoice("Choose an option (1-6): ", 1, 6);

            switch (choice) {
                case 1: manageStudents(); break;
                case 2: recordAttendance(); break;
                case 3: viewAttendance(); break;
                case 4: attendanceSummary(); break;
                case 5:
                    loggedIn = false;
                    System.out.println("You have been logged out.");
                    break;
                case 6:
                    loggedIn = false;
                    System.out.println("Thank you for using AttendEase.");
                    break;
                default:
                    System.out.println("Invalid menu option.");
            }
        }
    }

    private static void manageStudents() {
        System.out.println("\n--- MANAGE STUDENTS ---");
        System.out.println("1. Add student");
        System.out.println("2. List students");
        System.out.println("3. Return to main menu");
        int choice = readMenuChoice("Choose an option (1-3): ", 1, 3);
        switch (choice) {
            case 1: addStudent(); break;
            case 2: listStudents(); break;
            case 3: return;
            default: System.out.println("Invalid option.");
        }
    }

    private static void addStudent() {
        System.out.println("\nADD STUDENT");
        String id = readNonEmpty("Student ID: ");
        if (id.contains("|")) {
            System.out.println("Student ID cannot contain the | character.");
            return;
        }
        if (students.containsKey(id)) {
            System.out.println("A student with that ID already exists.");
            return;
        }
        String name = readNonEmpty("Student full name: ");
        if (name.contains("|")) {
            System.out.println("Name cannot contain the | character.");
            return;
        }
        Student student = new Student(id, name);
        students.put(id, student);
        saveStudents();
        System.out.println("Student added successfully.");
    }

    private static void listStudents() {
        System.out.println("\nSTUDENT LIST");
        if (students.isEmpty()) {
            System.out.println("No students have been added yet.");
            return;
        }
        for (Student s : students.values()) {
            System.out.println("ID: " + s.id + " | Name: " + s.name);
        }
    }

    private static void recordAttendance() {
        System.out.println("\n--- RECORD ATTENDANCE ---");
        if (students.isEmpty()) {
            System.out.println("Add at least one student before recording attendance.");
            return;
        }
        listStudents();
        String id = readNonEmpty("\nEnter student ID: ");
        if (!students.containsKey(id)) {
            System.out.println("Student ID was not found.");
            return;
        }

        LocalDate date = readDate("Session date (YYYY-MM-DD): ");
        if (findRecord(id, date) != null) {
            System.out.println("An attendance record already exists for this student on that date.");
            return;
        }

        System.out.println("1. Present");
        System.out.println("2. Absent");
        int statusChoice = readMenuChoice("Choose status (1-2): ", 1, 2);
        int minutes = 0;
        String status = "ABSENT";
        if (statusChoice == 1) {
            minutes = readInt("Minutes present in the session: ", 0, 1000);
            status = minutes >= MINIMUM_ATTENDANCE_MINUTES ? "PRESENT" : "ABSENT";
            if (minutes < MINIMUM_ATTENDANCE_MINUTES) {
                System.out.println("Below the " + MINIMUM_ATTENDANCE_MINUTES
                        + "-minute minimum. Final attendance status is ABSENT.");
            }
        }

        AttendanceRecord record = new AttendanceRecord(date, id, status, LocalTime.now().withSecond(0).withNano(0), minutes);
        records.add(record);
        saveAttendance();
        System.out.println("Attendance saved: " + status + ".");
    }

    private static void viewAttendance() {
        System.out.println("\n--- VIEW ATTENDANCE ---");
        if (records.isEmpty()) {
            System.out.println("No attendance records are available.");
            return;
        }
        String id = readLine("Enter student ID to filter, or press Enter for all records: ").trim();
        LocalDate date = null;
        String dateFilter = readLine("Enter date (YYYY-MM-DD) to filter, or press Enter for all dates: ").trim();
        if (!dateFilter.isEmpty()) {
            try {
                date = LocalDate.parse(dateFilter);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Showing records without a date filter.");
            }
        }

        int shown = 0;
        for (AttendanceRecord r : records) {
            if ((!id.isEmpty() && !r.studentId.equals(id)) || (date != null && !r.date.equals(date))) continue;
            printRecord(r);
            shown++;
        }
        if (shown == 0) System.out.println("No matching attendance records found.");

        System.out.println("\n1. Correct a record");
        System.out.println("2. Return");
        int choice = readMenuChoice("Choose an option (1-2): ", 1, 2);
        if (choice == 1) correctAttendance();
    }

    private static void correctAttendance() {
        String id = readNonEmpty("Student ID for the record to correct: ");
        LocalDate date = readDate("Date of the record (YYYY-MM-DD): ");
        AttendanceRecord r = findRecord(id, date);
        if (r == null) {
            System.out.println("Record not found.");
            return;
        }
        System.out.println("1. Present");
        System.out.println("2. Absent");
        int choice = readMenuChoice("Correct status (1-2): ", 1, 2);
        if (choice == 1) {
            int minutes = readInt("Correct minutes present: ", 0, 1000);
            r.minutesPresent = minutes;
            r.status = minutes >= MINIMUM_ATTENDANCE_MINUTES ? "PRESENT" : "ABSENT";
        } else {
            r.minutesPresent = 0;
            r.status = "ABSENT";
        }
        saveAttendance();
        System.out.println("Attendance record corrected.");
    }

    private static void attendanceSummary() {
        System.out.println("\n--- ATTENDANCE SUMMARY ---");
        LocalDate start = readDate("Start date (YYYY-MM-DD): ");
        LocalDate end = readDate("End date (YYYY-MM-DD): ");
        if (end.isBefore(start)) {
            System.out.println("End date cannot be earlier than start date.");
            return;
        }
        int present = 0;
        int absent = 0;
        for (AttendanceRecord r : records) {
            if (!r.date.isBefore(start) && !r.date.isAfter(end)) {
                if (r.status.equals("PRESENT")) present++;
                else absent++;
            }
        }
        int total = present + absent;
        double percentage = total == 0 ? 0.0 : (present * 100.0 / total);
        System.out.println("Period: " + start + " to " + end);
        System.out.println("Present: " + present);
        System.out.println("Absent: " + absent);
        System.out.println("Total records: " + total);
        System.out.printf(Locale.US, "Attendance percentage: %.2f%%%n", percentage);
    }

    private static void printRecord(AttendanceRecord r) {
        Student s = students.get(r.studentId);
        String name = s == null ? "Unknown student" : s.name;
        System.out.println("Date: " + r.date + " | ID: " + r.studentId + " | Name: " + name
                + " | Status: " + r.status + " | Check-in: " + r.checkIn
                + " | Minutes present: " + r.minutesPresent);
    }

    private static AttendanceRecord findRecord(String id, LocalDate date) {
        for (AttendanceRecord r : records) {
            if (r.studentId.equals(id) && r.date.equals(date)) return r;
        }
        return null;
    }

    // Recursion is used to re-prompt after invalid menu input (required course concept).
    private static int readMenuChoice(String prompt, int min, int max) {
        System.out.print(prompt);
        String value = INPUT.nextLine().trim();
        try {
            int choice = Integer.parseInt(value);
            if (choice >= min && choice <= max) return choice;
        } catch (NumberFormatException ignored) {
            // The safe message below handles invalid input.
        }
        System.out.println("Invalid input. Enter a number from " + min + " to " + max + ".");
        return readMenuChoice(prompt, min, max);
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int value = Integer.parseInt(INPUT.nextLine().trim());
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException ignored) {
                // Continue to the safe validation message.
            }
            System.out.println("Please enter a whole number between " + min + " and " + max + ".");
        }
    }

    private static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return LocalDate.parse(INPUT.nextLine().trim());
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Use YYYY-MM-DD (for example, 2026-12-01).");
            }
        }
    }

    private static String readNonEmpty(String prompt) {
        while (true) {
            String value = readLine(prompt).trim();
            if (!value.isEmpty()) return value;
            System.out.println("This field cannot be blank.");
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return INPUT.nextLine();
    }

    private static void loadStudents() throws IOException {
        if (!Files.exists(STUDENTS_FILE)) return;
        for (String line : Files.readAllLines(STUDENTS_FILE, StandardCharsets.UTF_8)) {
            String[] parts = line.split("\\|", 2);
            if (parts.length == 2) students.put(parts[0], new Student(parts[0], parts[1]));
        }
    }

    private static void saveStudents() {
        List<String> lines = new ArrayList<>();
        for (Student s : students.values()) lines.add(s.id + "|" + s.name);
        try {
            Files.write(STUDENTS_FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("Could not save student data. Check folder permissions.");
        }
    }

    private static void loadAttendance() throws IOException {
        if (!Files.exists(ATTENDANCE_FILE)) return;
        for (String line : Files.readAllLines(ATTENDANCE_FILE, StandardCharsets.UTF_8)) {
            String[] p = line.split("\\|", -1);
            if (p.length != 5) continue;
            try {
                records.add(new AttendanceRecord(LocalDate.parse(p[0]), p[1], p[2],
                        LocalTime.parse(p[3]), Integer.parseInt(p[4])));
            } catch (RuntimeException ignored) {
                // Ignore malformed records instead of crashing the application.
            }
        }
    }

    private static void saveAttendance() {
        List<String> lines = new ArrayList<>();
        for (AttendanceRecord r : records) {
            lines.add(r.date + "|" + r.studentId + "|" + r.status + "|" + r.checkIn + "|" + r.minutesPresent);
        }
        try {
            Files.write(ATTENDANCE_FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("Could not save attendance data. Check folder permissions.");
        }
    }

    private static class Student {
        private final String id;
        private final String name;
        private Student(String id, String name) { this.id = id; this.name = name; }
    }

    private static class AttendanceRecord {
        private final LocalDate date;
        private final String studentId;
        private String status;
        private final LocalTime checkIn;
        private int minutesPresent;
        private AttendanceRecord(LocalDate date, String studentId, String status,
                                  LocalTime checkIn, int minutesPresent) {
            this.date = date;
            this.studentId = studentId;
            this.status = status;
            this.checkIn = checkIn;
            this.minutesPresent = minutesPresent;
        }
    }
}
