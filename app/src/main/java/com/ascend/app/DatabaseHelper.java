
package com.ascend.app;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Calendar;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ascend.db";
    private static final int DATABASE_VERSION = 4;


    public DatabaseHelper(Context context) {
        super(context, getDatabaseName(context),
                null, DATABASE_VERSION);
    }

    private static String getDatabaseName(Context context) {

        SessionManager session = new SessionManager(context);

        long userId = session.getUserId();

        if (userId <= 0) {
            return "ascend_guest.db";
        }

        if (userId == 1) {
            return DATABASE_NAME;
        }

        return "ascend_user_" + userId + ".db";
    }


    // Create database
    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE tasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "task_name TEXT NOT NULL, " +
                        "task_date TEXT NOT NULL, " +
                        "completed INTEGER DEFAULT 0, " +
                        "completed_at TEXT, " +
                        "duration TEXT DEFAULT '', " +
                        "scheduled_time TEXT DEFAULT '', " +
                        "routine_id INTEGER DEFAULT 0, " +
                        "UNIQUE(task_name, task_date))"
        );

        createRoutineTable(db);
        createSkippedTasksTable(db);
    }

    // Create recurring routine table
    private void createRoutineTable(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS routines (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "task_name TEXT NOT NULL, " +
                        "duration TEXT DEFAULT '', " +
                        "scheduled_time TEXT DEFAULT '', " +
                        "start_date TEXT NOT NULL, " +
                        "repeat_days TEXT NOT NULL, " +
                        "active INTEGER DEFAULT 1)"
        );
    }

    // Remember skipped recurring tasks
    private void createSkippedTasksTable(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS skipped_tasks (" +
                        "routine_id INTEGER NOT NULL, " +
                        "task_date TEXT NOT NULL, " +
                        "PRIMARY KEY(routine_id, task_date))"
        );
    }

    // Upgrade without deleting existing data
    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {

        if (oldVersion < 2) {

            db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN " +
                            "duration TEXT DEFAULT ''"
            );
        }

        if (oldVersion < 3) {

            db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN " +
                            "scheduled_time TEXT DEFAULT ''"
            );

            db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN " +
                            "routine_id INTEGER DEFAULT 0"
            );

            createRoutineTable(db);
        }

        if (oldVersion < 4) {

            createSkippedTasksTable(db);
        }
    }

    // Get today's date
    public String getTodayDate() {

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "yyyy-MM-dd", Locale.US
                );

        return format.format(new Date());
    }

    // Get yesterday's date
    public String getYesterdayDate() {

        Calendar calendar = Calendar.getInstance();

        calendar.add(Calendar.DATE, -1);

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "yyyy-MM-dd", Locale.US
                );

        return format.format(calendar.getTime());
    }

    // Get current time
    public String getCurrentTime() {

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "HH:mm:ss", Locale.US
                );

        return format.format(new Date());
    }

    // Get current weekday
    public int getCurrentDay() {

        return Calendar.getInstance()
                .get(Calendar.DAY_OF_WEEK);
    }

    // Support existing dashboard
    public void addTask(String taskName) {

        addTask(taskName, "");
    }

    // Add task without scheduling
    public boolean addTask(
            String taskName,
            String duration
    ) {

        return addTask(
                taskName,
                duration,
                "",
                getTodayDate()
        );
    }

    // Add scheduled one-time task
    public boolean addTask(
            String taskName,
            String duration,
            String scheduledTime,
            String date
    ) {

        taskName = taskName.trim();

        if (taskName.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("task_name", taskName);
        values.put("duration", duration.trim());
        values.put("scheduled_time", scheduledTime);
        values.put("task_date", date);
        values.put("completed", 0);
        values.put("routine_id", 0);

        long result = db.insertWithOnConflict(
                "tasks",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );

        return result != -1;
    }

    // Add recurring routine
    public long addRoutine(
            String taskName,
            String duration,
            String scheduledTime,
            String startDate,
            String repeatDays
    ) {

        taskName = taskName.trim();

        if (taskName.isEmpty() ||
                repeatDays.isEmpty()) {

            return -1;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("task_name", taskName);
        values.put("duration", duration.trim());
        values.put("scheduled_time", scheduledTime);
        values.put("start_date", startDate);
        values.put("repeat_days", repeatDays);
        values.put("active", 1);

        return db.insert("routines", null, values);
    }

    // Retrieve active routines
    public Cursor getRoutines() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM routines " +
                        "WHERE active = 1 ORDER BY id ASC",
                null
        );
    }

    // Edit recurring routine
    public boolean editRoutine(
            int id,
            String taskName,
            String duration,
            String scheduledTime,
            String repeatDays
    ) {

        taskName = taskName.trim();

        if (taskName.isEmpty() ||
                repeatDays.isEmpty()) {

            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("task_name", taskName);
        values.put("duration", duration.trim());
        values.put("scheduled_time", scheduledTime);
        values.put("repeat_days", repeatDays);

        int result = db.update(
                "routines",
                values,
                "id = ? AND active = 1",
                new String[]{String.valueOf(id)}
        );

        return result > 0;
    }

    // Disable routine without deleting past history
    public void deleteRoutine(int id) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("active", 0);

        db.update(
                "routines",
                values,
                "id = ?",
                new String[]{String.valueOf(id)}
        );
    }

    // Skip recurring task for today only
    public void skipRoutineToday(
            int routineId,
            int taskId
    ) {

        SQLiteDatabase db = getWritableDatabase();

        String today = getTodayDate();

        db.beginTransaction();

        try {

            ContentValues values = new ContentValues();

            values.put("routine_id", routineId);
            values.put("task_date", today);

            db.insertWithOnConflict(
                    "skipped_tasks",
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_IGNORE
            );

            db.delete(
                    "tasks",
                    "id = ? AND task_date = ? " +
                            "AND routine_id = ?",
                    new String[]{
                            String.valueOf(taskId),
                            today,
                            String.valueOf(routineId)
                    }
            );

            db.setTransactionSuccessful();

        } finally {

            db.endTransaction();
        }
    }

    // Generate recurring tasks for today
    public void generateTodayTasks() {

        SQLiteDatabase db = getWritableDatabase();

        String today = getTodayDate();

        String currentDay =
                String.valueOf(getCurrentDay());

        db.beginTransaction();

        try {

            Cursor cursor = db.rawQuery(
                    "SELECT id, task_name, duration, " +
                            "scheduled_time, repeat_days " +
                            "FROM routines " +
                            "WHERE active = 1 " +
                            "AND start_date <= ? " +
                            "AND id NOT IN (" +
                            "SELECT routine_id FROM skipped_tasks " +
                            "WHERE task_date = ?)",
                    new String[]{today, today}
            );

            try {

                while (cursor.moveToNext()) {

                    int routineId = cursor.getInt(0);

                    String taskName = cursor.getString(1);

                    String duration = cursor.getString(2);

                    String scheduledTime =
                            cursor.getString(3);

                    String repeatDays =
                            cursor.getString(4);

                    if (!repeatDays.contains(currentDay)) {
                        continue;
                    }

                    // Prevent duplicate daily instances
                    Cursor existing = db.rawQuery(
                            "SELECT id FROM tasks " +
                                    "WHERE routine_id = ? " +
                                    "AND task_date = ?",
                            new String[]{
                                    String.valueOf(routineId),
                                    today
                            }
                    );

                    boolean alreadyExists;

                    try {

                        alreadyExists =
                                existing.moveToFirst();

                    } finally {

                        existing.close();
                    }

                    if (alreadyExists) {
                        continue;
                    }

                    ContentValues values =
                            new ContentValues();

                    values.put("task_name", taskName);
                    values.put("duration", duration);
                    values.put("scheduled_time", scheduledTime);
                    values.put("task_date", today);
                    values.put("routine_id", routineId);
                    values.put("completed", 0);

                    db.insertWithOnConflict(
                            "tasks",
                            null,
                            values,
                            SQLiteDatabase.CONFLICT_IGNORE
                    );
                }

            } finally {

                cursor.close();
            }

            db.setTransactionSuccessful();

        } finally {

            db.endTransaction();
        }
    }

    // Edit task using existing dashboard
    public boolean editTask(
            int id,
            String taskName,
            String duration
    ) {

        taskName = taskName.trim();

        if (taskName.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("task_name", taskName);
        values.put("duration", duration.trim());

        int result = db.updateWithOnConflict(
                "tasks",
                values,
                "id = ? AND task_date = ?",
                new String[]{
                        String.valueOf(id),
                        getTodayDate()
                },
                SQLiteDatabase.CONFLICT_IGNORE
        );

        return result > 0;
    }

    // Edit task with scheduled time
    public boolean editTask(
            int id,
            String taskName,
            String duration,
            String scheduledTime
    ) {

        taskName = taskName.trim();

        if (taskName.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("task_name", taskName);
        values.put("duration", duration.trim());
        values.put("scheduled_time", scheduledTime);

        int result = db.updateWithOnConflict(
                "tasks",
                values,
                "id = ? AND task_date = ?",
                new String[]{
                        String.valueOf(id),
                        getTodayDate()
                },
                SQLiteDatabase.CONFLICT_IGNORE
        );

        return result > 0;
    }

    // Delete today's task
    public void deleteTask(int id) {

        SQLiteDatabase db = getWritableDatabase();

        db.delete(
                "tasks",
                "id = ? AND task_date = ?",
                new String[]{
                        String.valueOf(id),
                        getTodayDate()
                }
        );
    }

    // Save completion using task ID
    public void updateTask(
            int id,
            boolean completed
    ) {

        SQLiteDatabase db = getWritableDatabase();

        String query = "UPDATE tasks " +
                "SET completed = ?, completed_at = ? " +
                "WHERE id = ? AND task_date = ?";

        db.execSQL(query, new Object[]{
                completed ? 1 : 0,
                completed ? getCurrentTime() : null,
                id,
                getTodayDate()
        });
    }

    // Support existing dashboard
    public void updateTask(
            String taskName,
            boolean completed
    ) {

        SQLiteDatabase db = getWritableDatabase();

        String query = "UPDATE tasks " +
                "SET completed = ?, completed_at = ? " +
                "WHERE task_name = ? AND task_date = ?";

        db.execSQL(query, new Object[]{
                completed ? 1 : 0,
                completed ? getCurrentTime() : null,
                taskName,
                getTodayDate()
        });
    }

    // Check task completion
    public boolean isTaskCompleted(String taskName) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT completed FROM tasks " +
                        "WHERE task_name = ? AND task_date = ?",
                new String[]{taskName, getTodayDate()}
        );

        try {

            return cursor.moveToFirst() &&
                    cursor.getInt(0) == 1;

        } finally {

            cursor.close();
        }
    }

    // Retrieve today's tasks
    public Cursor getTodayTasks() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT id, task_name, duration, " +
                        "completed, scheduled_time, routine_id " +
                        "FROM tasks WHERE task_date = ? " +
                        "ORDER BY CASE WHEN scheduled_time = '' " +
                        "THEN 1 ELSE 0 END, " +
                        "scheduled_time ASC, id ASC",
                new String[]{getTodayDate()}
        );
    }

    // Count total tasks for a date
    public int getTotalTasks(String date) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks " +
                        "WHERE task_date = ?",
                new String[]{date}
        );

        try {

            return cursor.moveToFirst() ?
                    cursor.getInt(0) : 0;

        } finally {

            cursor.close();
        }
    }

    // Count today's completed tasks
    public int getCompletedTasks() {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks " +
                        "WHERE task_date = ? AND completed = 1",
                new String[]{getTodayDate()}
        );

        try {

            return cursor.moveToFirst() ?
                    cursor.getInt(0) : 0;

        } finally {

            cursor.close();
        }
    }

    // Calculate today's progress
    public int getTodayProgress() {

        int total = getTotalTasks(getTodayDate());

        int completed = getCompletedTasks();

        return calculatePercentage(completed, total);
    }

    // Calculate actual graph progress
    public int getProgressAtTime(
            String date,
            String time
    ) {

        int total = getTotalTasks(date);

        if (total == 0) {
            return 0;
        }

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks " +
                        "WHERE task_date = ? " +
                        "AND completed = 1 " +
                        "AND completed_at <= ?",
                new String[]{date, time}
        );

        int completed;

        try {

            completed = cursor.moveToFirst() ?
                    cursor.getInt(0) : 0;

        } finally {

            cursor.close();
        }

        return calculatePercentage(completed, total);
    }

    // Calculate ideal progress from scheduled tasks
    public int getIdealProgressAtTime(
            String date,
            String time
    ) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor totalCursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks " +
                        "WHERE task_date = ? " +
                        "AND scheduled_time != ''",
                new String[]{date}
        );

        int total;

        try {

            total = totalCursor.moveToFirst() ?
                    totalCursor.getInt(0) : 0;

        } finally {

            totalCursor.close();
        }

        if (total == 0) {
            return 0;
        }

        Cursor plannedCursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks " +
                        "WHERE task_date = ? " +
                        "AND scheduled_time != '' " +
                        "AND scheduled_time <= ?",
                new String[]{date, time}
        );

        int planned;

        try {

            planned = plannedCursor.moveToFirst() ?
                    plannedCursor.getInt(0) : 0;

        } finally {

            plannedCursor.close();
        }

        return calculatePercentage(planned, total);
    }

    // Prevent premature 100 percent
    private int calculatePercentage(
            int completed,
            int total
    ) {

        if (total == 0) {
            return 0;
        }

        if (completed == total) {
            return 100;
        }

        return Math.min(
                99,
                Math.round(completed * 100f / total)
        );
    }

    // ==========================================
    // ROUTINE MANAGEMENT
    // ==========================================

    // Retrieve upcoming one-time tasks
    public Cursor getUpcomingTasks() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM tasks " +
                        "WHERE task_date > ? AND routine_id = 0 " +
                        "ORDER BY task_date ASC, " +
                        "CASE WHEN scheduled_time = '' " +
                        "THEN 1 ELSE 0 END, " +
                        "scheduled_time ASC, id ASC",
                new String[]{getTodayDate()}
        );
    }

    // Edit upcoming task
    public boolean editUpcomingTask(
            int id,
            String taskName,
            String duration,
            String scheduledTime,
            String date
    ) {

        taskName = taskName.trim();

        String today = getTodayDate();

        if (taskName.isEmpty() ||
                date.compareTo(today) < 0) {

            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("task_name", taskName);
        values.put("duration", duration.trim());
        values.put("scheduled_time", scheduledTime);
        values.put("task_date", date);

        int result = db.updateWithOnConflict(
                "tasks",
                values,
                "id = ? AND task_date > ? AND routine_id = 0",
                new String[]{
                        String.valueOf(id),
                        today
                },
                SQLiteDatabase.CONFLICT_IGNORE
        );

        return result > 0;
    }

    // Delete upcoming task
    public boolean deleteUpcomingTask(int id) {

        SQLiteDatabase db = getWritableDatabase();

        int result = db.delete(
                "tasks",
                "id = ? AND task_date > ? AND routine_id = 0",
                new String[]{
                        String.valueOf(id),
                        getTodayDate()
                }
        );

        return result > 0;
    }

    // Stop routine while preserving completed tasks
    public void stopRoutine(int id) {

        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();

        try {

            ContentValues values = new ContentValues();

            values.put("active", 0);

            db.update(
                    "routines",
                    values,
                    "id = ?",
                    new String[]{String.valueOf(id)}
            );

            db.delete(
                    "tasks",
                    "routine_id = ? AND task_date >= ? " +
                            "AND completed = 0",
                    new String[]{
                            String.valueOf(id),
                            getTodayDate()
                    }
            );

            db.setTransactionSuccessful();

        } finally {

            db.endTransaction();
        }
    }

    // Get previous days and their completion statistics
    public Cursor getHistory() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT task_date, " +
                        "COUNT(*) AS total_tasks, " +
                        "SUM(completed) AS completed_tasks " +
                        "FROM tasks " +
                        "WHERE task_date < ? " +
                        "GROUP BY task_date " +
                        "ORDER BY task_date DESC",
                new String[]{getTodayDate()}
        );
    }

    // Get saved tasks for a selected date
    public Cursor getTasksByDate(String date) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT task_name, duration, completed, " +
                        "scheduled_time, completed_at " +
                        "FROM tasks " +
                        "WHERE task_date = ? " +
                        "ORDER BY CASE WHEN scheduled_time = '' " +
                        "THEN 1 ELSE 0 END, scheduled_time ASC, id ASC",
                new String[]{date}
        );
    }

}
