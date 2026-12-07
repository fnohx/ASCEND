
package com.ascend.app;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.Locale;

public class FocusActivity extends AppCompatActivity {

    private TextView timerText;
    private TextView timerStatus;
    private TextView focusMinutesText;
    private TextView sessionCountText;

    private MaterialButton focusModeButton;
    private MaterialButton shortBreakButton;
    private MaterialButton longBreakButton;
    private MaterialButton startPauseButton;
    private MaterialButton resetTimerButton;

    private CircularProgressIndicator timerProgress;
    private CountDownTimer countDownTimer;

    private FocusDatabaseHelper focusDatabase;

    private long totalTime = 25 * 60 * 1000L;
    private long timeLeft = totalTime;

    private boolean isRunning = false;
    private int currentMode = 0;

    private int focusMinutes = 0;
    private int completedSessions = 0;

    private final int green = Color.parseColor("#496D56");
    private final int cream = Color.parseColor("#E8EADF");
    private final int darkGreen = Color.parseColor("#263D32");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_focus);

        focusDatabase = new FocusDatabaseHelper(this);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );

        timerText = findViewById(R.id.timerText);
        timerStatus = findViewById(R.id.timerStatus);
        timerProgress = findViewById(R.id.timerProgress);

        focusMinutesText = findViewById(R.id.focusMinutesText);
        sessionCountText = findViewById(R.id.sessionCountText);

        focusModeButton = findViewById(R.id.focusModeButton);
        shortBreakButton = findViewById(R.id.shortBreakButton);
        longBreakButton = findViewById(R.id.longBreakButton);

        startPauseButton = findViewById(R.id.startPauseButton);
        resetTimerButton = findViewById(R.id.resetTimerButton);

        // Open Focus Analytics
        findViewById(R.id.analyticsButton).setOnClickListener(v -> {

            Intent intent = new Intent(
                    FocusActivity.this,
                    FocusAnalyticsActivity.class
            );

            startActivity(intent);
        });

        focusModeButton.setOnClickListener(v -> selectMode(0));

        shortBreakButton.setOnClickListener(v -> selectMode(1));

        longBreakButton.setOnClickListener(v -> selectMode(2));

        startPauseButton.setOnClickListener(v -> {

            if (isRunning) {
                pauseTimer();
            } else {
                startTimer();
            }

        });

        resetTimerButton.setOnClickListener(v -> resetTimer());

        selectMode(0);

        updateStatistics();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (focusDatabase != null) {
            updateStatistics();
        }
    }

    private void selectMode(int mode) {

        cancelTimer();

        currentMode = mode;

        if (mode == 0) {

            totalTime = 25 * 60 * 1000L;

        } else if (mode == 1) {

            totalTime = 5 * 60 * 1000L;

        } else {

            totalTime = 15 * 60 * 1000L;
        }

        timeLeft = totalTime;

        updateModeButtons();
        updateTimerDisplay();
        updateIdleStatus();
    }

    private void startTimer() {

        if (timeLeft <= 0) {
            timeLeft = totalTime;
        }

        isRunning = true;

        startPauseButton.setText("Pause");

        if (currentMode == 0) {

            timerStatus.setText("STAY FOCUSED");

        } else {

            timerStatus.setText("TAKE A BREAK");
        }

        countDownTimer = new CountDownTimer(timeLeft, 1000) {

            @Override
            public void onTick(long millisUntilFinished) {

                timeLeft = millisUntilFinished;
                updateTimerDisplay();
            }

            @Override
            public void onFinish() {

                timeLeft = 0;
                isRunning = false;
                countDownTimer = null;

                updateTimerDisplay();

                if (currentMode == 0) {

                    saveCompletedSession();

                    timerStatus.setText("SESSION COMPLETE");

                } else {

                    timerStatus.setText("BREAK COMPLETE");

                    Toast.makeText(
                            FocusActivity.this,
                            "Break finished. Ready to focus?",
                            Toast.LENGTH_LONG
                    ).show();
                }

                startPauseButton.setText("Start again");
            }

        }.start();
    }

    private void saveCompletedSession() {

        int duration = (int) (totalTime / 60000L);

        try {

            boolean saved = focusDatabase.addFocusSession(duration);

            updateStatistics();

            if (saved) {

                Toast.makeText(
                        FocusActivity.this,
                        "Great work! Focus session saved.",
                        Toast.LENGTH_LONG
                ).show();

            } else {

                Toast.makeText(
                        FocusActivity.this,
                        "Unable to save focus session.",
                        Toast.LENGTH_LONG
                ).show();
            }

        } catch (Exception e) {

            Toast.makeText(
                    FocusActivity.this,
                    "Error saving focus session.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void pauseTimer() {

        cancelTimer();

        startPauseButton.setText("Resume");

        timerStatus.setText("PAUSED");
    }

    private void resetTimer() {

        cancelTimer();

        timeLeft = totalTime;

        updateTimerDisplay();

        updateIdleStatus();
    }

    private void cancelTimer() {

        if (countDownTimer != null) {

            countDownTimer.cancel();

            countDownTimer = null;
        }

        isRunning = false;
    }

    private void updateTimerDisplay() {

        long seconds = (timeLeft + 999) / 1000;

        long minutes = seconds / 60;

        long remainingSeconds = seconds % 60;

        String formattedTime = String.format(
                Locale.getDefault(),
                "%02d:%02d",
                minutes,
                remainingSeconds
        );

        timerText.setText(formattedTime);

        int progress = (int) (
                (timeLeft * 1000L) / totalTime
        );

        timerProgress.setProgressCompat(progress, true);
    }

    private void updateIdleStatus() {

        if (currentMode == 0) {

            timerStatus.setText("TIME TO FOCUS");

            startPauseButton.setText("Start focusing");

        } else {

            timerStatus.setText("TIME TO REST");

            startPauseButton.setText("Start break");
        }
    }

    private void updateModeButtons() {

        styleModeButton(
                focusModeButton,
                currentMode == 0
        );

        styleModeButton(
                shortBreakButton,
                currentMode == 1
        );

        styleModeButton(
                longBreakButton,
                currentMode == 2
        );
    }

    private void styleModeButton(
            MaterialButton button,
            boolean selected
    ) {

        button.setBackgroundTintList(
                ColorStateList.valueOf(
                        selected ? green : cream
                )
        );

        button.setTextColor(
                selected ? Color.WHITE : darkGreen
        );
    }

    private void updateStatistics() {

        focusMinutes = focusDatabase.getTodayFocusMinutes();

        completedSessions = focusDatabase.getTodaySessionCount();

        focusMinutesText.setText(
                focusMinutes + " min"
        );

        sessionCountText.setText(
                String.valueOf(completedSessions)
        );
    }

    @Override
    protected void onDestroy() {

        cancelTimer();

        if (focusDatabase != null) {
            focusDatabase.close();
        }

        super.onDestroy();
    }
}
