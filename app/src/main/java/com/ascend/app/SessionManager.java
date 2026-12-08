
package com.ascend.app;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME =
            "ascend_session";

    private static final String KEY_USER_ID =
            "user_id";

    private final SharedPreferences preferences;

    public SessionManager(Context context) {

        preferences = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );
    }

    // Save the logged-in user's ID
    public void createSession(long userId) {

        preferences.edit()
                .putLong(KEY_USER_ID, userId)
                .apply();
    }

    // Check whether a login session exists
    public boolean isLoggedIn() {

        return getUserId() > 0;
    }

    // Get the current user's ID
    public long getUserId() {

        return preferences.getLong(
                KEY_USER_ID, -1
        );
    }

    // Remove the login session
    public void logout() {

        preferences.edit()
                .clear()
                .apply();
    }
}
