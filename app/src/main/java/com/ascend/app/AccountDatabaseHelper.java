
package com.ascend.app;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class AccountDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME =
            "ascend_accounts.db";

    private static final int DATABASE_VERSION = 1;

    public AccountDatabaseHelper(Context context) {

        super(context, DATABASE_NAME, null,
                DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE users (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "name TEXT NOT NULL, " +
                        "email TEXT NOT NULL UNIQUE, " +
                        "password_hash TEXT NOT NULL, " +
                        "salt TEXT NOT NULL)"
        );
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        // Future account database upgrades.
    }

    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String hashPassword(
            String password, byte[] salt) {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                600000,
                256
        );

        try {

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            byte[] hash =
                    factory.generateSecret(spec).getEncoded();

            return Base64.encodeToString(
                    hash, Base64.NO_WRAP
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Password processing failed", e
            );

        } finally {

            spec.clearPassword();
        }
    }

    public boolean emailExists(String email) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT id FROM users WHERE email = ?",
                new String[]{normalizeEmail(email)})) {

            return cursor.moveToFirst();
        }
    }

    public long registerUser(
            String name,
            String email,
            String password) {

        if (name.trim().isEmpty() ||
                email.trim().isEmpty() ||
                password.length() < 8) {

            return -1;
        }

        byte[] salt = new byte[16];

        new SecureRandom().nextBytes(salt);

        ContentValues values = new ContentValues();

        values.put("name", name.trim());
        values.put("email", normalizeEmail(email));

        values.put(
                "password_hash",
                hashPassword(password, salt)
        );

        values.put(
                "salt",
                Base64.encodeToString(
                        salt, Base64.NO_WRAP
                )
        );

        return getWritableDatabase().insertWithOnConflict(
                "users",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );
    }

    public long loginUser(
            String email, String password) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT id, password_hash, salt " +
                        "FROM users WHERE email = ?",
                new String[]{normalizeEmail(email)})) {

            if (cursor.moveToFirst()) {

                long userId = cursor.getLong(0);

                String savedHash = cursor.getString(1);

                byte[] salt = Base64.decode(
                        cursor.getString(2),
                        Base64.NO_WRAP
                );

                String enteredHash =
                        hashPassword(password, salt);

                boolean matches = MessageDigest.isEqual(
                        Base64.decode(savedHash, Base64.NO_WRAP),
                        Base64.decode(enteredHash, Base64.NO_WRAP)
                );

                if (matches) {
                    return userId;
                }
            }
        }

        return -1;
    }

    public Cursor getUser(long userId) {

        return getReadableDatabase().rawQuery(
                "SELECT id, name, email " +
                        "FROM users WHERE id = ?",
                new String[]{String.valueOf(userId)}
        );
    }

    public boolean updateName(
            long userId, String name) {

        if (name.trim().isEmpty()) {
            return false;
        }

        ContentValues values = new ContentValues();

        values.put("name", name.trim());

        return getWritableDatabase().update(
                "users",
                values,
                "id = ?",
                new String[]{String.valueOf(userId)}
        ) > 0;
    }
}
