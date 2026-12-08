
package com.ascend.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class FocusDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ascend_focus.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_NAME = "focus_sessions";


    public FocusDatabaseHelper(Context context) {
        super(context, getDatabaseName(context), null, DATABASE_VERSION);
    }

    private static String getDatabaseName(Context context) {

        SessionManager session = new SessionManager(context);

        long userId = session.getUserId();

        if (userId <= 0) {
            return "ascend_focus_guest.db";
        }

        if (userId == 1) {
            return DATABASE_NAME;
        }

        return "ascend_focus_user_" + userId + ".db";
    }


    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE " + TABLE_NAME + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "duration INTEGER NOT NULL, " +
                        "session_date TEXT NOT NULL, " +
                        "completed_at TEXT NOT NULL)"
        );

        db.execSQL(
                "CREATE INDEX idx_focus_date ON " +
                        TABLE_NAME + "(session_date)"
        );
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {
        // Future database migrations will go here.
    }

    public boolean addFocusSession(int duration) {

        if (duration <= 0) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        Date now = new Date();

        ContentValues values = new ContentValues();

        values.put("duration", duration);

        values.put("session_date",
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                ).format(now));

        values.put("completed_at",
                new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss",
                        Locale.US
                ).format(now));

        long result = db.insert(
                TABLE_NAME,
                null,
                values
        );

        return result != -1;
    }

    public int getTodayFocusMinutes() {

        return getFocusMinutesForDate(getTodayDate());
    }

    public int getTodaySessionCount() {

        return getSessionCountForDate(getTodayDate());
    }

    public int getFocusMinutesForDate(String date) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(duration), 0) FROM " +
                        TABLE_NAME +
                        " WHERE session_date = ?",
                new String[]{date}
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }

            return 0;
        }
    }

    public int getSessionCountForDate(String date) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " +
                        TABLE_NAME +
                        " WHERE session_date = ?",
                new String[]{date}
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }

            return 0;
        }
    }

    public int getWeeklyFocusMinutes() {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(duration), 0) FROM " +
                        TABLE_NAME +
                        " WHERE session_date BETWEEN ? AND ?",
                new String[]{
                        getWeekStartDate(),
                        getTodayDate()
                }
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }

            return 0;
        }
    }

    public int getWeeklySessionCount() {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " +
                        TABLE_NAME +
                        " WHERE session_date BETWEEN ? AND ?",
                new String[]{
                        getWeekStartDate(),
                        getTodayDate()
                }
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }

            return 0;
        }
    }

    public Cursor getSessionHistory() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT id, duration, session_date, completed_at FROM " +
                        TABLE_NAME +
                        " ORDER BY completed_at DESC, id DESC",
                null
        );
    }

    private String getTodayDate() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    private String getWeekStartDate() {

        Calendar calendar = Calendar.getInstance();

        int day = calendar.get(Calendar.DAY_OF_WEEK);

        int difference = (day - Calendar.MONDAY + 7) % 7;

        calendar.add(Calendar.DAY_OF_MONTH, -difference);

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }
}
