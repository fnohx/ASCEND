
package com.ascend.app;

import android.os.Bundle;
import android.content.Intent;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText nameInput;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText confirmPasswordInput;

    private TextInputLayout nameLayout;
    private TextInputLayout confirmPasswordLayout;

    private TextView authTitle;
    private TextView authSubtitle;
    private TextView switchAuthText;

    private MaterialButton authButton;

    private SessionManager sessionManager;

    private boolean registrationMode = false;
    private boolean processing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });

        sessionManager = new SessionManager(this);

        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);

        confirmPasswordInput =
                findViewById(R.id.confirmPasswordInput);

        nameLayout = findViewById(R.id.nameLayout);

        confirmPasswordLayout =
                findViewById(R.id.confirmPasswordLayout);

        authTitle = findViewById(R.id.authTitle);
        authSubtitle = findViewById(R.id.authSubtitle);
        switchAuthText = findViewById(R.id.switchAuthText);

        authButton = findViewById(R.id.authButton);

        switchAuthText.setOnClickListener(view -> {

            if (!processing) {

                registrationMode = !registrationMode;

                updateMode();
            }
        });

        authButton.setOnClickListener(view -> {

            if (!processing) {
                authenticate();
            }
        });

        updateMode();
    }

    private void updateMode() {

        nameLayout.setVisibility(
                registrationMode ? View.VISIBLE : View.GONE
        );

        confirmPasswordLayout.setVisibility(
                registrationMode ? View.VISIBLE : View.GONE
        );

        passwordInput.setText("");
        confirmPasswordInput.setText("");

        nameInput.setError(null);
        emailInput.setError(null);
        passwordInput.setError(null);
        confirmPasswordInput.setError(null);

        if (registrationMode) {

            authTitle.setText("Create your account");

            authSubtitle.setText(
                    "Begin your growth journey today."
            );

            authButton.setText("Create Account");

            switchAuthText.setText(
                    "Already have an account? Sign in"
            );

        } else {

            authTitle.setText("Welcome back");

            authSubtitle.setText(
                    "Sign in to continue your journey."
            );

            authButton.setText("Sign In");

            switchAuthText.setText(
                    "New to ASCEND? Create an account"
            );
        }
    }

    private String readInput(TextInputEditText input) {

        return input.getText() == null ?
                "" : input.getText().toString();
    }

    private void authenticate() {

        String name = readInput(nameInput).trim();
        String email = readInput(emailInput).trim();

        String password = readInput(passwordInput);

        String confirmPassword =
                readInput(confirmPasswordInput);

        if (registrationMode && name.isEmpty()) {

            nameInput.setError("Enter your name");
            nameInput.requestFocus();

            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            emailInput.setError("Enter a valid email address");
            emailInput.requestFocus();

            return;
        }

        if (password.length() < 8) {

            passwordInput.setError(
                    "Password must contain at least 8 characters"
            );

            passwordInput.requestFocus();

            return;
        }

        if (registrationMode &&
                !password.equals(confirmPassword)) {

            confirmPasswordInput.setError(
                    "Passwords do not match"
            );

            confirmPasswordInput.requestFocus();

            return;
        }

        final boolean registering = registrationMode;

        setProcessing(true);

        new Thread(() -> {

            long userId = -1;
            String errorMessage = null;

            AccountDatabaseHelper database =
                    new AccountDatabaseHelper(
                            getApplicationContext()
                    );

            try {

                if (registering) {

                    if (database.emailExists(email)) {

                        errorMessage =
                                "This email is already registered.";

                    } else {

                        userId = database.registerUser(
                                name, email, password
                        );

                        if (userId <= 0) {

                            errorMessage =
                                    "Unable to create account.";
                        }
                    }

                } else {

                    userId = database.loginUser(
                            email, password
                    );

                    if (userId <= 0) {

                        errorMessage =
                                "Incorrect email or password.";
                    }
                }

            } catch (Exception e) {

                errorMessage =
                        "Authentication failed. Please try again.";

            } finally {

                database.close();
            }

            final long resultId = userId;
            final String resultError = errorMessage;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                setProcessing(false);

                if (resultId > 0 && resultError == null) {

                    sessionManager.createSession(resultId);

                    Toast.makeText(
                            this,
                            registering ?
                                    "Account created successfully!" :
                                    "Welcome back!",
                            Toast.LENGTH_SHORT
                    ).show();

                    openDashboard();

                } else {

                    Toast.makeText(
                            this,
                            resultError == null ?
                                    "Please try again." : resultError,
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

        }).start();
    }

    private void setProcessing(boolean active) {

        processing = active;

        authButton.setEnabled(!active);
        switchAuthText.setEnabled(!active);

        nameInput.setEnabled(!active);
        emailInput.setEnabled(!active);
        passwordInput.setEnabled(!active);
        confirmPasswordInput.setEnabled(!active);

        if (active) {

            authButton.setText("Please wait...");

        } else {

            authButton.setText(
                    registrationMode ?
                            "Create Account" : "Sign In"
            );
        }
    }

    private void openDashboard() {

        Intent intent = new Intent(
                LoginActivity.this,
                DashboardActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}
