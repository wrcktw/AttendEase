# AttendEase

A console-based Java attendance manager for a teacher.

## Requirements
Java JDK 17 or newer

## Run in VS Code
Extract this ZIP to a folder.
Open the `AttendEase` folder in VS Code (File → Open Folder).
Open `Main.java`.
Open Terminal → New Terminal.
Run: 

  javac Main.java
  java Main

On the first run, the program asks you to create the teacher username and password.

The program creates a `data` folder automatically. It stores the teacher password hash, students and attendance records there. Keep this folder with your project.

## Features
First-run teacher account setup with salted PBKDF2-HMAC-SHA256 password hashing.
Generic login failure message and temporary 60-second lockout after five consecutive failed attempts.
Add/list students; rejects blank fields and duplicate student IDs.
Record present/absent attendance, check-in time and minutes present.
A present record only counts as PRESENT when the student meets the 30-minute minimum.
Prevents duplicate attendance records for the same student and date.
Search attendance by student ID and/or date; correct an existing record.
Attendance summary for a date range with present/absent counts and percentage.
Input validation, `Scanner`, variables, `if/else`, `switch`, loops, methods and recursion.

## Important project notes
**This is an educational prototype**
Face recognition is not implemented in this Milestone 2 version; it was optional in the Milestone 1 proposal. Manual attendance is provided. It will be in milestone 3 version.
The 30-minute minimum is a prototype setting. Confirm the required duration with the customer and change `MINIMUM_ATTENDANCE_MINUTES` in `Main.java` if needed.
The program's data files are created locally when you run it. The ZIP contains no real student records.