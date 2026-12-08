
package com.ascend.app;

import android.os.Bundle;
import android.content.SharedPreferences;
import android.widget.RadioGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

public class RegainActivity extends AppCompatActivity {

    private RadioGroup moodGroup;

    private CheckBox stepOne;
    private CheckBox stepTwo;
    private CheckBox stepThree;

    private TextView recoveryMessage;
    private TextView recoveryProgress;

    private MaterialButton restartButton;

    private SharedPreferences preferences;

    private boolean restoring = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_regain);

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

        moodGroup = findViewById(R.id.moodGroup);

        stepOne = findViewById(R.id.recoveryStepOne);
        stepTwo = findViewById(R.id.recoveryStepTwo);
        stepThree = findViewById(R.id.recoveryStepThree);

        recoveryMessage = findViewById(R.id.recoveryMessage);
        recoveryProgress = findViewById(R.id.recoveryProgress);

        restartButton = findViewById(R.id.restartButton);

        preferences = getSharedPreferences(
                "\"regain_preferences_\" + new SessionManager(this).getUserId()", MODE_PRIVATE
        );

        findViewById(R.id.backButton).setOnClickListener(
                view -> finish()
        );

        moodGroup.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    updateRecoveryPlan(checkedId);

                    if (!restoring) {

                        stepOne.setChecked(false);
                        stepTwo.setChecked(false);
                        stepThree.setChecked(false);

                        updateProgress();
                        saveProgress();
                    }
                });

        stepOne.setOnCheckedChangeListener(
                (button, checked) -> onStepChanged()
        );

        stepTwo.setOnCheckedChangeListener(
                (button, checked) -> onStepChanged()
        );

        stepThree.setOnCheckedChangeListener(
                (button, checked) -> onStepChanged()
        );

        restartButton.setOnClickListener(view -> {

            if (moodGroup.getCheckedRadioButtonId() == -1) {

                Toast.makeText(
                        this,
                        "Select how you are feeling first.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            preferences.edit().clear().apply();

            Toast.makeText(
                    this,
                    "A fresh start. Keep growing!",
                    Toast.LENGTH_LONG
            ).show();

            finish();
        });

        restoreProgress();
    }

    private void updateRecoveryPlan(int moodId) {

        if (moodId == R.id.moodTired) {

            recoveryMessage.setText(
                    "Give yourself some time to recover."
            );

            stepOne.setText("Drink some water");
            stepTwo.setText("Take a short rest");
            stepThree.setText("Choose one easy task");

        } else if (moodId == R.id.moodOverwhelmed) {

            recoveryMessage.setText(
                    "Focus on one small step at a time."
            );

            stepOne.setText("Take a moment to relax");
            stepTwo.setText("Choose one priority");
            stepThree.setText("Break it into smaller steps");

        } else if (moodId == R.id.moodDistracted) {

            recoveryMessage.setText(
                    "Create a space where you can focus."
            );

            stepOne.setText("Put distractions away");
            stepTwo.setText("Choose one task");
            stepThree.setText("Plan a short focus session");

        } else if (moodId == R.id.moodReady) {

            recoveryMessage.setText(
                    "Start small and build momentum."
            );

            stepOne.setText("Review today's tasks");
            stepTwo.setText("Choose your first task");
            stepThree.setText("Set a realistic goal");

        } else {

            recoveryMessage.setText(
                    "Select how you feel to begin."
            );

            stepOne.setText("Take a short break");
            stepTwo.setText("Choose one manageable task");
            stepThree.setText("Set a small goal");
        }

        boolean selected = moodId != -1;

        stepOne.setEnabled(selected);
        stepTwo.setEnabled(selected);
        stepThree.setEnabled(selected);
    }

    private void onStepChanged() {

        if (!restoring) {

            updateProgress();
            saveProgress();
        }
    }

    private void updateProgress() {

        int completed = 0;

        if (stepOne.isChecked()) completed++;
        if (stepTwo.isChecked()) completed++;
        if (stepThree.isChecked()) completed++;

        recoveryProgress.setText(
                completed + " of 3 steps completed"
        );

        if (completed == 3) {

            recoveryProgress.setText(
                    "3 of 3 steps completed. Well done!"
            );
        }
    }

    private void saveProgress() {

        preferences.edit()
                .putInt("mood",
                        moodGroup.getCheckedRadioButtonId())
                .putBoolean("step_one", stepOne.isChecked())
                .putBoolean("step_two", stepTwo.isChecked())
                .putBoolean("step_three", stepThree.isChecked())
                .apply();
    }

    private void restoreProgress() {

        restoring = true;

        int mood = preferences.getInt("mood", -1);

        if (mood != -1) {
            moodGroup.check(mood);
        }

        updateRecoveryPlan(mood);

        stepOne.setChecked(
                preferences.getBoolean("step_one", false)
        );

        stepTwo.setChecked(
                preferences.getBoolean("step_two", false)
        );

        stepThree.setChecked(
                preferences.getBoolean("step_three", false)
        );

        restoring = false;

        updateProgress();
    }
}
