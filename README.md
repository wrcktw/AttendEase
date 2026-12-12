# AttendEase

A console attendance manager for a teacher, written in Java. It's one file (`Main.java`), uses no external libraries, and saves everything to plain text files.

## Running it

You need JDK 17 or newer (check with `javac -version`). From inside the `AttendEase` folder:

    javac Main.java
    java Main

The first time you run it, it asks you to set a teacher username and password. After that you log in every time. Run it from inside the project folder, because the program looks for its `data` folder in the current directory.

## What it does

- **Login:** the password is hashed with a salt before saving, so it's never stored in plain text. Five wrong attempts locks the account for 60 seconds, and restarting the program doesn't reset that.
- **Students:** add a student (ID and name) and list all students. Duplicate IDs are rejected.
- **Attendance:** record a student as present or absent for a date. A student only counts as present if they attended at least 30 minutes, otherwise they're saved as absent. You can't record the same student twice on one date.
- **View and correct:** search records by student ID, date, or both, and fix a record if you made a mistake.
- **Summary:** pick a start and end date to see how many present and absent records there are, and the attendance percentage.

## Where the data goes

The program creates a `data/` folder next to `Main.java`:

- `teacher.txt` holds the username, salt, password hash, and lockout info
- `students.txt` holds one student per line as `id|name`
- `attendance.txt` holds one record per line as `date|id|status|check-in|minutes`

If you delete the `data` folder you lose all records. Deleting only `teacher.txt` resets the teacher account. `data/` is in `.gitignore` so student records don't get committed.

## Not done yet

Face recognition isn't included. It was an optional idea in my Milestone 1 proposal, so attendance is entered manually for now. I'm planning to look at it for Milestone 3.

The 30-minute rule is set by `MIN_MINUTES` at the top of `Main.java` if you want to change it.

## Notes

it was a group effort and we will have great improvements for the final presentation 
