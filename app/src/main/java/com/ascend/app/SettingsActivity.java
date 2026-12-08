
package com.ascend.app;

import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SettingsActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    private String appVersion = "1.0";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        // Check login session
        if (!sessionManager.isLoggedIn()) {

            openLogin();
            return;
        }

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_settings);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Display app version
        loadAppVersion();

        // Return to Dashboard
        findViewById(R.id.backButton)
                .setOnClickListener(view -> finish());

        // Open Profile
        findViewById(R.id.profileOption)
                .setOnClickListener(view -> {

                    Intent intent = new Intent(
                            SettingsActivity.this,
                            ProfileActivity.class
                    );

                    startActivity(intent);
                });

        // Open privacy information
        findViewById(R.id.privacyOption)
                .setOnClickListener(view ->
                        showPrivacyInformation());

        // Open About ASCEND
        findViewById(R.id.aboutOption)
                .setOnClickListener(view ->
                        showAboutInformation());

        // Logout confirmation
        findViewById(R.id.logoutButton)
                .setOnClickListener(view ->
                        confirmLogout());
    }

    // Retrieve installed application version
    private void loadAppVersion() {

        try {

            PackageInfo packageInfo =
                    getPackageManager().getPackageInfo(
                            getPackageName(), 0
                    );

            if (packageInfo.versionName != null) {

                appVersion = packageInfo.versionName;
            }

        } catch (Exception e) {

            appVersion = "1.0";
        }

        TextView versionText =
                findViewById(R.id.versionText);

        versionText.setText("Version " + appVersion);
    }

    // Data and privacy information
    private void showPrivacyInformation() {

        new AlertDialog.Builder(this)

                .setTitle("Data & Privacy")

                .setMessage(
                        "ASCEND stores your account information, " +
                                "tasks, routines and history locally.\n\n" +

                                "Your password is stored as a salted hash, " +
                                "not as plain text.\n\n" +

                                "Task and routine data are separated " +
                                "between registered accounts.\n\n" +

                                "Logging out does not delete your saved data.\n\n" +

                                "Clearing application data or uninstalling " +
                                "ASCEND may permanently remove local records."
                )

                .setPositiveButton("OK", null)

                .show();
    }

    // About application
    private void showAboutInformation() {

        new AlertDialog.Builder(this)

                .setTitle("About ASCEND")

                .setMessage(
                        "ASCEND\n" +
                                "Version " + appVersion + "\n\n" +

                                "A personal growth and productivity " +
                                "application designed to help you build " +
                                "better habits, manage daily routines " +
                                "and track your progress.\n\n" +

                                "Built using Java, XML and SQLite " +
                                "in Android Studio.\n\n" +

                                "Grow at your own pace."
                )

                .setPositiveButton("OK", null)

                .show();
    }

    // Confirm before logging out
    private void confirmLogout() {

        new AlertDialog.Builder(this)

                .setTitle("Log Out?")

                .setMessage(
                        "Are you sure you want to log out?\n\n" +
                                "Your saved data will remain available " +
                                "when you sign in again."
                )

                .setNegativeButton("Cancel", null)

                .setPositiveButton(
                        "Log Out",
                        (dialog, which) -> logout()
                )

                .show();
    }

    // Clear session without deleting account data
    private void logout() {

        sessionManager.logout();

        Toast.makeText(
                this,
                "Logged out successfully",
                Toast.LENGTH_SHORT
        ).show();

        openLogin();
    }

    // Open Login and clear previous activity stack
    private void openLogin() {

        Intent intent = new Intent(
                this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}
