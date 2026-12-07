
package com.ascend.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ascend.db";
    private static final int DATABASE_VERSION = 1;

    // Constructor
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Create the tasks table
    @Override
    public void onCreate(SQLiteDatabase db) {

        String query = "CREATE TABLE tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "task_name TEXT NOT NULL, " +
                "task_date TEXT NOT NULL, " +
                "completed INTEGER DEFAULT 0, " +
                "completed_at TEXT, " +
                "UNIQUE(task_name, task_date))";

        db.execSQL(query);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {
        // Future database upgrades
    }

    // Get today's date
    public String getTodayDate() {

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        return format.format(new Date());
    }

    // Get current time
    public String getCurrentTime() {

        SimpleDateFormat format =
                new SimpleDateFormat("HH:mm:ss", Locale.US);

        return format.format(new Date());
    }

    // Create a daily task if it does not exist
    public void addTask(String taskName) {

        SQLiteDatabase db = getWritableDatabase();

        String query = "INSERT OR IGNORE INTO tasks " +
                "(task_name, task_date, completed) " +
                "VALUES (?, ?, 0)";

        db.execSQL(query, new Object[]{
                taskName, getTodayDate()
        });
    }

    // Save task completion
    public void updateTask(String taskName, boolean completed) {

        SQLiteDatabase db = getWritableDatabase();

        int status = 0;
        String time = null;

        if (completed) {
            status = 1;
            time = getCurrentTime();
        }

        String query = "UPDATE tasks " +
                "SET completed = ?, completed_at = ? " +
                "WHERE task_name = ? AND task_date = ?";

        db.execSQL(query, new Object[]{
                status, time, taskName, getTodayDate()
        });
    }

    // Check whether a task is completed
    public boolean isTaskCompleted(String taskName) {

        SQLiteDatabase db = getReadableDatabase();

        String query = "SELECT completed FROM tasks " +
                "WHERE task_name = ? AND task_date = ?";

        Cursor cursor = db.rawQuery(query, new String[]{
                taskName, getTodayDate()
        });

        boolean completed = false;

        if (cursor.moveToFirst()) {
            completed = cursor.getInt(0) == 1;
        }

        cursor.close();

        return completed;
    }

    // Get yesterday's date
    public String getYesterdayDate() {

        java.util.Calendar calendar =
                java.util.Calendar.getInstance();

        calendar.add(java.util.Calendar.DATE, -1);

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        return format.format(calendar.getTime());
    }

    // Calculate progress at a particular time
    public int getProgressAtTime(String date, String time) {

        SQLiteDatabase db = getReadableDatabase();

        String query = "SELECT COUNT(*) FROM tasks " +
                "WHERE task_date = ? " +
                "AND completed = 1 " +
                "AND completed_at <= ?";

        Cursor cursor = db.rawQuery(query, new String[]{
                date, time
        });

        int completedTasks = 0;

        if (cursor.moveToFirst()) {
            completedTasks = cursor.getInt(0);
        }

        cursor.close();

        return Math.round(completedTasks * 100f / 3);
    }

}
