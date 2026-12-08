
package com.ascend.app;

import android.os.Bundle;
import android.database.Cursor;
import android.content.Intent;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private TextView profileInitial;
    private TextView profileName;
    private TextView profileEmail;

    private TextInputEditText profileNameInput;

    private AccountDatabaseHelper accountDatabase;
    private SessionManager sessionManager;

    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        userId = sessionManager.getUserId();

        if (userId <= 0) {

            openLogin();
            return;
        }

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_profile);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (view, insets) -> {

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

        accountDatabase =
                new AccountDatabaseHelper(this);

        profileInitial =
                findViewById(R.id.profileInitial);

        profileName =
                findViewById(R.id.profileName);

        profileEmail =
                findViewById(R.id.profileEmail);

        profileNameInput =
                findViewById(R.id.profileNameInput);

        MaterialButton saveButton =
                findViewById(R.id.saveProfileButton);

        findViewById(R.id.backButton)
                .setOnClickListener(view -> finish());

        saveButton.setOnClickListener(view ->
                saveProfile());

        loadProfile();
    }

    // Retrieve registered account information
    private void loadProfile() {

        try (Cursor cursor =
                     accountDatabase.getUser(userId)) {

            if (cursor.moveToFirst()) {

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("name")
                );

                String email = cursor.getString(
                        cursor.getColumnIndexOrThrow("email")
                );

                profileName.setText(name);

                profileNameInput.setText(name);

                profileEmail.setText(email);

                updateInitial(name);

            } else {

                sessionManager.logout();

                openLogin();
            }
        }
    }

    // Generate avatar initial
    private void updateInitial(String name) {

        name = name.trim();

        if (!name.isEmpty()) {

            String initial = name.substring(
                    0, name.offsetByCodePoints(0, 1)
            ).toUpperCase(Locale.ROOT);

            profileInitial.setText(initial);

        } else {

            profileInitial.setText("A");
        }
    }

    // Save updated name
    private void saveProfile() {

        String name = profileNameInput.getText() == null
                ? ""
                : profileNameInput.getText()
                .toString().trim();

        if (name.isEmpty()) {

            profileNameInput.setError(
                    "Name cannot be empty"
            );

            profileNameInput.requestFocus();

            return;
        }

        boolean success =
                accountDatabase.updateName(userId, name);

        if (success) {

            profileName.setText(name);

            profileNameInput.setText(name);

            updateInitial(name);

            Toast.makeText(
                    this,
                    "Profile updated successfully!",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            Toast.makeText(
                    this,
                    "Unable to update profile.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Redirect invalid sessions to Login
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

    @Override
    protected void onDestroy() {

        if (accountDatabase != null) {

            accountDatabase.close();
        }

        super.onDestroy();
    }
}
