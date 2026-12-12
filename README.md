# AttendEase

A console-based Java attendance manager for a teacher. Single file (`Main.java`), no external libraries, data stored in plain text files.

## Requirements

- Java JDK 17 or newer (needs `javac` to compile, not just the JRE)
- A terminal (VS Code's built-in terminal works fine)

Check your version with:

    java -version
    javac -version

## How to run

1. Extract the ZIP to a folder.
2. Open the `AttendEase` folder in VS Code (File > Open Folder), or `cd` into it in any terminal.
3. Compile and run:

       javac Main.java
       java Main

On the first run the program asks you to create the teacher username and password. After that, it asks you to sign in every time.

Run it from inside the `AttendEase` folder so the `data` folder is created and found in the same place each time.

## Data storage

The program creates a `data/` folder automatically next to `Main.java`:

| File             | Contents                                                      |
|------------------|---------------------------------------------------------------|
| `teacher.txt`    | `username\|salt\|hash\|failed attempts\|locked until` (never the password) |
| `students.txt`   | One student per line: `id\|name`                              |
| `attendance.txt` | One record per line: `date\|id\|status\|check-in\|minutes`    |

Keep this folder with your project or your students and attendance records are lost. Delete `data/teacher.txt` to reset the teacher account. `data/` is listed in `.gitignore` so real records are never committed.

## Features

### 1. Teacher account and secure login
- **First-run setup:** creates the teacher username and password (minimum 8 characters, entered twice to confirm).
- **Hidden typing:** passwords are not shown on screen when you run the program in a real terminal. Some IDE consoles cannot hide input, so the program prints a notice at startup in that case.
- **Password protection:** the password is never stored. Only a salted PBKDF2-HMAC-SHA256 hash is saved (120,000 iterations, random 16-byte salt).
- **Generic failure message:** a wrong login always says only "Login failed.", so it does not reveal whether the username or the password was wrong.
- **Lockout:** after five consecutive failed attempts the account is locked for 60 seconds, with a live countdown. The lockout is saved to `teacher.txt`, so closing and reopening the program does not clear it.

### 2. Manage students (menu option 1)
- **Add student:** asks for a student ID and full name. Blank fields are rejected, duplicate IDs are rejected, and the `|` character is not allowed (it is the file separator).
- **List students:** shows every student's ID and name.

### 3. Record attendance (menu option 2)
- Choose a student by ID, enter the session date (`YYYY-MM-DD`) and mark Present or Absent.
- For Present, enter the minutes the student attended. The check-in time is recorded automatically.
- **30-minute rule:** a student only counts as PRESENT if they attended at least 30 minutes. Fewer minutes are saved as ABSENT, and the program tells you so.
- **No duplicates:** only one record is allowed per student per date.

### 4. View attendance and correct records (menu option 3)
- **Search/filter:** by student ID, by date, by both, or leave both blank to see everything.
- Each result shows date, ID, name, status, check-in time and minutes present.
- **Correct a record:** after viewing, choose "Correct a record", enter the student ID and date, then set the new status and minutes. The 30-minute rule is applied again.

### 5. Attendance summary (menu option 4)
- Enter a start and end date.
- Shows the number of Present and Absent records, the total, and the attendance percentage (two decimal places) for that period.

### 6. Logout / Exit (menu options 5 and 6)
- **Logout** ends the session. **Exit** closes the program.

### Safe error messages
The program never shows a Java stack trace. Unreadable data files, a damaged account file, input that ends unexpectedly (Ctrl+D / Ctrl+Z) or any other unexpected error produces a short, plain message and the program closes safely.

### Input validation
Every prompt is validated: menu choices must be in range, dates must be `YYYY-MM-DD`, numbers must be whole numbers in range, and text fields cannot be blank. Invalid input shows a message and asks again. The code uses `Scanner`, variables, `if/else`, `switch`, loops, methods and recursion (every re-prompt after invalid input).

## Notes

- **This is an educational prototype.**
- Face recognition is **not** implemented in this Milestone 2 version. It was optional in the Milestone 1 proposal, and manual attendance is provided instead. It is planned for Milestone 3.
- The 30-minute minimum is a prototype setting. To change it, edit `MIN_MINUTES` at the top of `Main.java`.
- The ZIP contains no real student records. Data files are created locally when you run it.
