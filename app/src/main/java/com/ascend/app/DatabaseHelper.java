
package com.ascend.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Calendar;
import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ascend.db";
    private static final int DATABASE_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Create database
    @Override
    public void onCreate(SQLiteDatabase db) {

        String query = "CREATE TABLE tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "task_name TEXT NOT NULL, " +
                "task_date TEXT NOT NULL, " +
                "completed INTEGER DEFAULT 0, " +
                "completed_at TEXT, " +
                "duration TEXT DEFAULT '', " +
                "UNIQUE(task_name, task_date))";

        db.execSQL(query);
    }

    // Upgrade database without deleting old data
    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        if (oldVersion < 2) {

            db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN " +
                            "duration TEXT DEFAULT ''"
            );
        }
    }

    // Get today's date
    public String getTodayDate() {

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        return format.format(new Date());
    }

    // Get yesterday's date
    public String getYesterdayDate() {

        Calendar calendar = Calendar.getInstance();

        calendar.add(Calendar.DATE, -1);

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        return format.format(calendar.getTime());
    }

    // Get current time
    public String getCurrentTime() {

        SimpleDateFormat format =
                new SimpleDateFormat("HH:mm:ss", Locale.US);

        return format.format(new Date());
    }

    // Support existing dashboard
    public void addTask(String taskName) {

        addTask(taskName, "");
    }

    // Add a customizable task
    public boolean addTask(String taskName, String duration) {

        taskName = taskName.trim();

        if (taskName.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        android.content.ContentValues values =
                new android.content.ContentValues();

        values.put("task_name", taskName);
        values.put("task_date", getTodayDate());
        values.put("duration", duration.trim());
        values.put("completed", 0);

        long result = db.insertWithOnConflict(
                "tasks",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );

        return result != -1;
    }

    // Edit an existing task
    public boolean editTask(int id,
                            String taskName,
                            String duration) {

        taskName = taskName.trim();

        if (taskName.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        android.content.ContentValues values =
                new android.content.ContentValues();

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

    // Delete a task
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
    public void updateTask(int id, boolean completed) {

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
    public void updateTask(String taskName,
                           boolean completed) {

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

        boolean completed = false;

        if (cursor.moveToFirst()) {
            completed = cursor.getInt(0) == 1;
        }

        cursor.close();

        return completed;
    }

    // Retrieve all today's tasks
    public Cursor getTodayTasks() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT id, task_name, duration, completed " +
                        "FROM tasks WHERE task_date = ? " +
                        "ORDER BY id ASC",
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

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();

        return total;
    }

    // Count today's completed tasks
    public int getCompletedTasks() {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM tasks " +
                        "WHERE task_date = ? AND completed = 1",
                new String[]{getTodayDate()}
        );

        int completed = 0;

        if (cursor.moveToFirst()) {
            completed = cursor.getInt(0);
        }

        cursor.close();

        return completed;
    }

    // Calculate today's overall progress
    public int getTodayProgress() {

        int total = getTotalTasks(getTodayDate());
        int completed = getCompletedTasks();

        if (total == 0) {
            return 0;
        }

        return Math.round(completed * 100f / total);
    }

    // Calculate graph progress dynamically
    public int getProgressAtTime(String date, String time) {

        int total = getTotalTasks(date);

        if (total == 0) {
            return 0;
        }

        SQLiteDatabase db = getReadableDatabase();

        String query = "SELECT COUNT(*) FROM tasks " +
                "WHERE task_date = ? " +
                "AND completed = 1 " +
                "AND completed_at <= ?";

        Cursor cursor = db.rawQuery(
                query,
                new String[]{date, time}
        );

        int completedTasks = 0;

        if (cursor.moveToFirst()) {
            completedTasks = cursor.getInt(0);
        }

        cursor.close();

        return Math.round(completedTasks * 100f / total);
    }
}
