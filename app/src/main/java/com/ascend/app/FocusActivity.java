
package com.ascend.app;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.content.Intent;
import android.content.SharedPreferences;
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
    private SharedPreferences preferences;

    private static final String PREF_NAME = "ascend_focus_timer";

    private static final int IDLE = 0;
    private static final int RUNNING = 1;
    private static final int PAUSED = 2;
    private static final int COMPLETED = 3;

    private long totalTime = 25 * 60 * 1000L;
    private long timeLeft = totalTime;
    private long endTime = 0;

    private int timerState = IDLE;
    private int currentMode = 0;

    private final int green = Color.parseColor("#496D56");
    private final int cream = Color.parseColor("#E8EADF");
    private final int darkGreen = Color.parseColor("#263D32");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_focus);

        focusDatabase = new FocusDatabaseHelper(this);


        preferences = getSharedPreferences(
                PREF_NAME + "_" + new SessionManager(this).getUserId(),
                MODE_PRIVATE
        );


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

            if (timerState == RUNNING) {
                pauseTimer();
            } else {
                startTimer();
            }

        });

        resetTimerButton.setOnClickListener(v -> resetTimer());
    }

    @Override
    protected void onStart() {
        super.onStart();

        restoreTimerState();
    }

    @Override
    protected void onResume() {
        super.onResume();

        updateStatistics();
    }

    private long getModeDuration(int mode) {

        if (mode == 1) {
            return 5 * 60 * 1000L;
        }

        if (mode == 2) {
            return 15 * 60 * 1000L;
        }

        return 25 * 60 * 1000L;
    }

    private void saveTimerState() {

        preferences.edit()
                .putInt("currentMode", currentMode)
                .putInt("timerState", timerState)
                .putLong("timeLeft", timeLeft)
                .putLong("endTime", endTime)
                .commit();
    }

    private void restoreTimerState() {

        cancelCountdown();

        currentMode = preferences.getInt("currentMode", 0);

        totalTime = getModeDuration(currentMode);

        timerState = preferences.getInt("timerState", IDLE);

        timeLeft = preferences.getLong("timeLeft", totalTime);

        endTime = preferences.getLong("endTime", 0);

        timeLeft = Math.max(0, Math.min(timeLeft, totalTime));

        updateModeButtons();

        if (timerState == RUNNING) {

            timeLeft = Math.max(
                    0,
                    Math.min(
                            totalTime,
                            endTime - System.currentTimeMillis()
                    )
            );

            if (timeLeft <= 0) {

                finishTimer();

            } else {

                updateTimerDisplay();
                updateTimerStatus();
                launchCountdown();
            }

        } else {

            updateTimerDisplay();
            updateTimerStatus();
        }
    }

    private void selectMode(int mode) {

        cancelCountdown();

        currentMode = mode;

        totalTime = getModeDuration(mode);

        timeLeft = totalTime;

        endTime = 0;

        timerState = IDLE;

        saveTimerState();

        updateModeButtons();
        updateTimerDisplay();
        updateTimerStatus();
    }

    private void startTimer() {

        cancelCountdown();

        if (timeLeft <= 0) {
            timeLeft = totalTime;
        }

        timerState = RUNNING;

        endTime = System.currentTimeMillis() + timeLeft;

        saveTimerState();

        updateTimerStatus();
        updateTimerDisplay();

        launchCountdown();
    }

    private void launchCountdown() {

        cancelCountdown();

        countDownTimer = new CountDownTimer(timeLeft, 1000) {

            @Override
            public void onTick(long millisUntilFinished) {

                timeLeft = Math.max(
                        0,
                        Math.min(
                                totalTime,
                                endTime - System.currentTimeMillis()
                        )
                );

                updateTimerDisplay();

                if (timeLeft <= 0) {
                    finishTimer();
                }
            }

            @Override
            public void onFinish() {

                if (timerState != RUNNING) {
                    return;
                }

                timeLeft = Math.max(
                        0,
                        Math.min(
                                totalTime,
                                endTime - System.currentTimeMillis()
                        )
                );

                if (timeLeft > 0) {
                    launchCountdown();
                } else {
                    finishTimer();
                }
            }

        }.start();
    }

    private void finishTimer() {

        if (timerState != RUNNING) {
            return;
        }

        cancelCountdown();

        timeLeft = 0;

        endTime = 0;

        timerState = COMPLETED;

        saveTimerState();

        updateTimerDisplay();
        updateTimerStatus();

        if (currentMode == 0) {

            saveCompletedSession();

        } else {

            Toast.makeText(
                    this,
                    "Break finished. Ready to focus?",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void pauseTimer() {

        timeLeft = Math.max(
                0,
                Math.min(
                        totalTime,
                        endTime - System.currentTimeMillis()
                )
        );

        if (timeLeft <= 0) {
            finishTimer();
            return;
        }

        cancelCountdown();

        timerState = PAUSED;

        endTime = 0;

        saveTimerState();

        updateTimerDisplay();
        updateTimerStatus();
    }

    private void resetTimer() {

        cancelCountdown();

        timeLeft = totalTime;

        endTime = 0;

        timerState = IDLE;

        saveTimerState();

        updateTimerDisplay();
        updateTimerStatus();
    }

    private void cancelCountdown() {

        if (countDownTimer != null) {

            countDownTimer.cancel();

            countDownTimer = null;
        }
    }

    private void saveCompletedSession() {

        int duration = (int) (totalTime / 60000L);

        try {

            boolean saved = focusDatabase.addFocusSession(duration);

            updateStatistics();

            if (saved) {

                Toast.makeText(
                        this,
                        "Great work! Focus session saved.",
                        Toast.LENGTH_LONG
                ).show();

            } else {

                Toast.makeText(
                        this,
                        "Unable to save focus session.",
                        Toast.LENGTH_LONG
                ).show();
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Error saving focus session.",
                    Toast.LENGTH_LONG
            ).show();
        }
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

    private void updateTimerStatus() {

        if (timerState == RUNNING) {

            startPauseButton.setText("Pause");

            timerStatus.setText(
                    currentMode == 0
                            ? "STAY FOCUSED"
                            : "TAKE A BREAK"
            );

        } else if (timerState == PAUSED) {

            startPauseButton.setText("Resume");

            timerStatus.setText("PAUSED");

        } else if (timerState == COMPLETED) {

            startPauseButton.setText("Start again");

            timerStatus.setText(
                    currentMode == 0
                            ? "SESSION COMPLETE"
                            : "BREAK COMPLETE"
            );

        } else {

            if (currentMode == 0) {

                timerStatus.setText("TIME TO FOCUS");

                startPauseButton.setText("Start focusing");

            } else {

                timerStatus.setText("TIME TO REST");

                startPauseButton.setText("Start break");
            }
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

        int focusMinutes = focusDatabase.getTodayFocusMinutes();

        int completedSessions = focusDatabase.getTodaySessionCount();

        focusMinutesText.setText(
                focusMinutes + " min"
        );

        sessionCountText.setText(
                String.valueOf(completedSessions)
        );
    }

    @Override
    protected void onStop() {

        cancelCountdown();

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        cancelCountdown();

        if (focusDatabase != null) {
            focusDatabase.close();
        }

        super.onDestroy();
    }
}
