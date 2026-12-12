import java.io.Console;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Main {
    static final Scanner IN = new Scanner(System.in);
    static final Path DIR = Paths.get("data"), USERS = DIR.resolve("teacher.txt"),
            STUDENTS = DIR.resolve("students.txt"), ATTENDANCE = DIR.resolve("attendance.txt");
    static final int MIN_MINUTES = 30, MAX_ATTEMPTS = 5; // MIN_MINUTES = required minutes present
    static final Map<String, String> students = new LinkedHashMap<>();
    static final List<Rec> records = new ArrayList<>();

    static class Rec {
        LocalDate date; String id, status; LocalTime checkIn; int mins;
        Rec(LocalDate d, String i, String s, LocalTime c, int m) { date = d; id = i; status = s; checkIn = c; mins = m; }
        void set(int m) { mins = m; status = m >= MIN_MINUTES ? "PRESENT" : "ABSENT"; }
        public String toString() { return date + "|" + id + "|" + status + "|" + checkIn + "|" + mins; }
    }

    public static void main(String[] args) {
        try {
            Files.createDirectories(DIR);
            for (String l : read(STUDENTS)) { String[] p = l.split("\\|", 2); if (p.length == 2) students.put(p[0], p[1]); }
            for (String l : read(ATTENDANCE)) {
                String[] p = l.split("\\|", -1);
                try { if (p.length == 5) records.add(new Rec(LocalDate.parse(p[0]), p[1], p[2], LocalTime.parse(p[3]), Integer.parseInt(p[4]))); }
                catch (RuntimeException ignored) { } // skip malformed records
            }
            p("==================================\n          ATTENDEASE\n   Teacher Attendance Manager\n==================================");
            if (System.console() == null) p("This console shows typed passwords. Use a terminal for hidden input.");
            if (!Files.exists(USERS)) createAccount();
            if (login()) mainMenu(); else p("Unable to sign in. Goodbye.");
        } catch (IOException e) {
            p("The application could not access its data files. Check folder permissions.");
        } catch (NoSuchElementException e) {
            p("\nInput ended. The program has closed.");
        } catch (Exception e) {
            p("An unexpected error occurred. The program has closed.");
        } finally { IN.close(); }
    }

    static void createAccount() throws Exception {
        p("\nFIRST-TIME SETUP\nCreate the teacher account used to access AttendEase.");
        String user = nonEmpty("Choose a username: "), pw;
        while (true) {
            pw = secret("Choose a password (at least 8 characters): ");
            if (pw.length() < 8) p("Password must contain at least 8 characters.");
            else if (pw.equals(secret("Confirm password: "))) break;
            else p("Passwords do not match. Try again.");
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        saveAccount(new String[]{user, Base64.getEncoder().encodeToString(salt), hash(pw, salt)}, 0, 0);
        p("Teacher account created successfully. Please sign in.\n");
    }

    static boolean login() throws Exception {
        String[] acc = read(USERS).stream().filter(l -> !l.isBlank()).findFirst().orElse("").split("\\|", -1);
        if (acc.length != 3 && acc.length != 5) { p("Teacher account data is invalid. Contact your project administrator."); return false; }
        int fails = acc.length == 5 ? Integer.parseInt(acc[3]) : 0;       // saved so a restart cannot clear the lockout
        long lockedUntil = acc.length == 5 ? Long.parseLong(acc[4]) : 0;
        while (true) {
            long left = lockedUntil - System.currentTimeMillis();
            if (left > 0) {
                p("Account temporarily locked. Please wait " + (left + 999) / 1000 + " seconds before trying again.");
                Thread.sleep(Math.min(left, 1000L));
                continue;
            }
            p("\nTEACHER LOGIN");
            String user = nonEmpty("Username: "), pw = secret("Password: ");
            boolean ok;
            try { ok = user.equals(acc[0]) & hash(pw, Base64.getDecoder().decode(acc[1])).equals(acc[2]); }
            catch (IllegalArgumentException e) { p("Login failed."); return false; }
            if (ok) { saveAccount(acc, 0, 0); p("\nLogin successful. Welcome, " + acc[0] + "!"); return true; }
            p("Login failed."); // generic: doesn't reveal which field was wrong
            if (++fails >= MAX_ATTEMPTS) {
                fails = 0;
                lockedUntil = System.currentTimeMillis() + 60_000L;
                p("Too many failed attempts. The account is locked for 60 seconds.");
            }
            saveAccount(acc, fails, lockedUntil);
        }
    }

    static void saveAccount(String[] a, int fails, long lockedUntil) throws IOException {
        Files.write(USERS, List.of(String.join("|", a[0], a[1], a[2], "" + fails, "" + lockedUntil)), StandardCharsets.UTF_8);
    }

    static String hash(String pw, byte[] salt) throws Exception {
        return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec(pw.toCharArray(), salt, 120_000, 256)).getEncoded());
    }

    static void mainMenu() {
        for (boolean run = true; run; ) {
            p("\n========== MAIN MENU ==========");
            switch (pick("Choose an option", "Manage students", "Record attendance", "View attendance",
                    "Attendance summary", "Logout", "Exit")) {
                case 1 -> manageStudents();
                case 2 -> recordAttendance();
                case 3 -> viewAttendance();
                case 4 -> summary();
                case 5 -> { run = false; p("You have been logged out."); }
                case 6 -> { run = false; p("Thank you for using AttendEase."); }
            }
        }
    }

    static void manageStudents() {
        p("\n--- MANAGE STUDENTS ---");
        int c = pick("Choose an option", "Add student", "List students", "Return to main menu");
        if (c == 1) addStudent(); else if (c == 2) listStudents();
    }

    static void addStudent() {
        p("\nADD STUDENT");
        String id = nonEmpty("Student ID: ");
        if (id.contains("|")) { p("Student ID cannot contain the | character."); return; }
        if (students.containsKey(id)) { p("A student with that ID already exists."); return; }
        String name = nonEmpty("Student full name: ");
        if (name.contains("|")) { p("Name cannot contain the | character."); return; }
        students.put(id, name);
        write(STUDENTS, students.entrySet().stream().map(e -> e.getKey() + "|" + e.getValue()).toList(), "student");
        p("Student added successfully.");
    }

    static void listStudents() {
        p("\nSTUDENT LIST");
        if (students.isEmpty()) p("No students have been added yet.");
        students.forEach((i, n) -> p("ID: " + i + " | Name: " + n));
    }

    static void recordAttendance() {
        p("\n--- RECORD ATTENDANCE ---");
        if (students.isEmpty()) { p("Add at least one student before recording attendance."); return; }
        listStudents();
        String id = nonEmpty("\nEnter student ID: ");
        if (!students.containsKey(id)) { p("Student ID was not found."); return; }
        LocalDate date = readDate("Session date (YYYY-MM-DD): ");
        if (find(id, date) != null) { p("An attendance record already exists for this student on that date."); return; }
        Rec r = new Rec(date, id, "ABSENT", LocalTime.now().withSecond(0).withNano(0), 0);
        if (pick("Choose status", "Present", "Absent") == 1) {
            r.set(readMinutes("Minutes present in the session: "));
            if (r.mins < MIN_MINUTES) p("Below the " + MIN_MINUTES + "-minute minimum. Final attendance status is ABSENT.");
        }
        records.add(r);
        saveAttendance();
        p("Attendance saved: " + r.status + ".");
    }

    static void viewAttendance() {
        p("\n--- VIEW ATTENDANCE ---");
        if (records.isEmpty()) { p("No attendance records are available."); return; }
        String id = line("Enter student ID to filter, or press Enter for all records: ").trim();
        String f = line("Enter date (YYYY-MM-DD) to filter, or press Enter for all dates: ").trim();
        LocalDate date = null;
        if (!f.isEmpty()) try { date = LocalDate.parse(f); }
        catch (DateTimeParseException e) { p("Invalid date. Showing records without a date filter."); }
        int shown = 0;
        for (Rec r : records) {
            if ((!id.isEmpty() && !r.id.equals(id)) || (date != null && !r.date.equals(date))) continue;
            p("Date: " + r.date + " | ID: " + r.id + " | Name: " + students.getOrDefault(r.id, "Unknown student")
                    + " | Status: " + r.status + " | Check-in: " + r.checkIn + " | Minutes present: " + r.mins);
            shown++;
        }
        if (shown == 0) p("No matching attendance records found.");
        p("");
        if (pick("Choose an option", "Correct a record", "Return") == 1) correctAttendance();
    }

    static void correctAttendance() {
        String id = nonEmpty("Student ID for the record to correct: ");
        Rec r = find(id, readDate("Date of the record (YYYY-MM-DD): "));
        if (r == null) { p("Record not found."); return; }
        r.set(pick("Correct status", "Present", "Absent") == 1 ? readMinutes("Correct minutes present: ") : 0);
        saveAttendance();
        p("Attendance record corrected.");
    }

    static void summary() {
        p("\n--- ATTENDANCE SUMMARY ---");
        LocalDate start = readDate("Start date (YYYY-MM-DD): "), end = readDate("End date (YYYY-MM-DD): ");
        if (end.isBefore(start)) { p("End date cannot be earlier than start date."); return; }
        int present = 0, total = 0;
        for (Rec r : records)
            if (!r.date.isBefore(start) && !r.date.isAfter(end)) { total++; if (r.status.equals("PRESENT")) present++; }
        p("Period: " + start + " to " + end + "\nPresent: " + present + "\nAbsent: " + (total - present) + "\nTotal records: " + total);
        System.out.printf(Locale.US, "Attendance percentage: %.2f%%%n", total == 0 ? 0.0 : present * 100.0 / total);
    }

    static Rec find(String id, LocalDate date) {
        return records.stream().filter(r -> r.id.equals(id) && r.date.equals(date)).findFirst().orElse(null);
    }

    // ---- input helpers ----
    static int pick(String label, String... opts) {
        for (int i = 0; i < opts.length; i++) p((i + 1) + ". " + opts[i]);
        return num(label + " (1-" + opts.length + "): ", 1, opts.length, "Invalid input. Enter a number from 1 to " + opts.length + ".");
    }

    static int readMinutes(String prompt) { return num(prompt, 0, 1000, "Please enter a whole number between 0 and 1000."); }

    // Recursion re-prompts after invalid input
    static int num(String prompt, int min, int max, String error) {
        System.out.print(prompt);
        try { int v = Integer.parseInt(IN.nextLine().trim()); if (v >= min && v <= max) return v; }
        catch (NumberFormatException ignored) { }
        p(error);
        return num(prompt, min, max, error);
    }

    static LocalDate readDate(String prompt) {
        try { return LocalDate.parse(line(prompt).trim()); }
        catch (DateTimeParseException e) { p("Invalid date. Use YYYY-MM-DD (for example, 2026-12-01)."); return readDate(prompt); }
    }

    static String nonEmpty(String prompt) {
        String v = line(prompt).trim();
        if (!v.isEmpty()) return v;
        p("This field cannot be blank.");
        return nonEmpty(prompt);
    }

    // Hides typing when run in a real terminal; falls back to normal input in IDE consoles.
    static String secret(String prompt) {
        Console c = System.console();
        if (c == null) return nonEmpty(prompt);
        while (true) {
            char[] v = c.readPassword("%s", prompt);
            if (v == null) throw new NoSuchElementException();
            if (!new String(v).trim().isEmpty()) return new String(v).trim();
            p("This field cannot be blank.");
        }
    }

    static String line(String prompt) { System.out.print(prompt); return IN.nextLine(); }
    static void p(Object o) { System.out.println(o); }

    // ---- storage ----
    static List<String> read(Path f) throws IOException { return Files.exists(f) ? Files.readAllLines(f, StandardCharsets.UTF_8) : List.of(); }

    static void write(Path f, List<String> lines, String what) {
        try { Files.write(f, lines, StandardCharsets.UTF_8); }
        catch (IOException e) { p("Could not save " + what + " data. Check folder permissions."); }
    }

    static void saveAttendance() { write(ATTENDANCE, records.stream().map(Rec::toString).toList(), "attendance"); }
}
