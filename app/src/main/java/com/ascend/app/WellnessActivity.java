
package com.ascend.app;

import android.os.Bundle;
import android.content.SharedPreferences;
import android.content.Intent;
import android.widget.TextView;
import android.widget.CheckBox;
import android.widget.ProgressBar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WellnessActivity extends AppCompatActivity {

    private TextView waterCountText;
    private TextView hydrationMessage;
    private TextView wellnessProgressText;

    private MaterialButton removeWaterButton;

    private CheckBox nutritionCheck;
    private CheckBox activityCheck;
    private CheckBox breakCheck;
    private CheckBox sleepCheck;

    private ProgressBar wellnessProgressBar;

    private SharedPreferences preferences;

    private int waterCount = 0;

    private boolean restoring = false;

    private String currentDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        SessionManager sessionManager =
                new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {

            Intent intent = new Intent(
                    this, LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_wellness);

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

        // Separate wellness storage for each account
        preferences = getSharedPreferences(
                "wellness_preferences_" +
                        sessionManager.getUserId(),
                MODE_PRIVATE
        );

        // Connect UI elements
        waterCountText =
                findViewById(R.id.waterCountText);

        hydrationMessage =
                findViewById(R.id.hydrationMessage);

        wellnessProgressText =
                findViewById(R.id.wellnessProgressText);

        wellnessProgressBar =
                findViewById(R.id.wellnessProgressBar);

        nutritionCheck =
                findViewById(R.id.nutritionCheck);

        activityCheck =
                findViewById(R.id.activityCheck);

        breakCheck =
                findViewById(R.id.breakCheck);

        sleepCheck =
                findViewById(R.id.sleepCheck);

        removeWaterButton =
                findViewById(R.id.removeWaterButton);

        MaterialButton addWaterButton =
                findViewById(R.id.addWaterButton);

        // Return to Discover
        findViewById(R.id.backButton)
                .setOnClickListener(view -> finish());

        // Add one glass
        addWaterButton.setOnClickListener(view -> {

            checkDate();

            if (waterCount < Integer.MAX_VALUE) {

                waterCount++;

                updateHydration();

                saveProgress();
            }
        });

        // Remove one glass
        removeWaterButton.setOnClickListener(view -> {

            checkDate();

            if (waterCount > 0) {

                waterCount--;

                updateHydration();

                saveProgress();
            }
        });

        // Wellness checklist
        nutritionCheck.setOnCheckedChangeListener(
                (button, checked) -> onHabitChanged()
        );

        activityCheck.setOnCheckedChangeListener(
                (button, checked) -> onHabitChanged()
        );

        breakCheck.setOnCheckedChangeListener(
                (button, checked) -> onHabitChanged()
        );

        sleepCheck.setOnCheckedChangeListener(
                (button, checked) -> onHabitChanged()
        );

        // Educational guides
        findViewById(R.id.nutritionGuideButton)
                .setOnClickListener(view ->
                        showNutritionGuide());

        findViewById(R.id.sleepGuideButton)
                .setOnClickListener(view ->
                        showSleepGuide());

        findViewById(R.id.activityGuideButton)
                .setOnClickListener(view ->
                        showActivityGuide());

        findViewById(R.id.mentalGuideButton)
                .setOnClickListener(view ->
                        showMentalGuide());

        loadProgress();
    }

    // Get today's date
    private String getTodayDate() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    // Check whether a new day has started
    private void checkDate() {

        if (!getTodayDate().equals(currentDate)) {

            loadProgress();
        }
    }

    // Load saved daily progress
    private void loadProgress() {

        restoring = true;

        currentDate = getTodayDate();

        String savedDate = preferences.getString(
                "date", ""
        );

        if (!currentDate.equals(savedDate)) {

            // Reset progress for the new day
            preferences.edit()
                    .clear()
                    .putString("date", currentDate)
                    .apply();
        }

        waterCount = Math.max(
                0,
                preferences.getInt("water_count", 0)
        );

        nutritionCheck.setChecked(
                preferences.getBoolean("nutrition", false)
        );

        activityCheck.setChecked(
                preferences.getBoolean("activity", false)
        );

        breakCheck.setChecked(
                preferences.getBoolean("breaks", false)
        );

        sleepCheck.setChecked(
                preferences.getBoolean("sleep", false)
        );

        restoring = false;

        updateHydration();

        updateWellnessProgress();
    }

    // Save daily progress
    private void saveProgress() {

        if (restoring) {
            return;
        }

        preferences.edit()

                .putString("date", currentDate)

                .putInt("water_count", waterCount)

                .putBoolean(
                        "nutrition",
                        nutritionCheck.isChecked()
                )

                .putBoolean(
                        "activity",
                        activityCheck.isChecked()
                )

                .putBoolean(
                        "breaks",
                        breakCheck.isChecked()
                )

                .putBoolean(
                        "sleep",
                        sleepCheck.isChecked()
                )

                .apply();
    }

    // Handle checklist changes
    private void onHabitChanged() {

        if (restoring) {
            return;
        }

        if (!getTodayDate().equals(currentDate)) {

            loadProgress();

            return;
        }

        updateWellnessProgress();

        saveProgress();
    }

    // Update hydration counter
    private void updateHydration() {

        waterCountText.setText(
                String.valueOf(waterCount)
        );

        removeWaterButton.setEnabled(
                waterCount > 0
        );

        if (waterCount == 0) {

            hydrationMessage.setText(
                    "Record your water intake throughout the day."
            );

        } else {

            hydrationMessage.setText(
                    "Water intake recorded. Listen to your body's needs."
            );
        }
    }

    // Calculate completed wellness habits
    private void updateWellnessProgress() {

        int completed = 0;

        if (nutritionCheck.isChecked()) {
            completed++;
        }

        if (activityCheck.isChecked()) {
            completed++;
        }

        if (breakCheck.isChecked()) {
            completed++;
        }

        if (sleepCheck.isChecked()) {
            completed++;
        }

        wellnessProgressBar.setProgress(completed);

        if (completed == 4) {

            wellnessProgressText.setText(
                    "4/4 habits completed. Great work!"
            );

        } else {

            wellnessProgressText.setText(
                    completed + "/4 habits completed"
            );
        }
    }

    // Balanced nutrition guide
    private void showNutritionGuide() {

        showGuide(
                "Balanced Nutrition",

                "1. Eat a variety of foods\n" +
                        "Include vegetables, fruits, whole grains " +
                        "and suitable protein sources.\n\n" +

                        "2. Maintain regular meals\n" +
                        "Choose a meal schedule that suits " +
                        "your daily routine and needs.\n\n" +

                        "3. Stay hydrated\n" +
                        "Drink water according to your needs, " +
                        "activity and environment.\n\n" +

                        "4. Choose balanced portions\n" +
                        "Include different food groups " +
                        "rather than relying on one type of food.\n\n" +

                        "5. Practice mindful eating\n" +
                        "Eat at a comfortable pace and pay " +
                        "attention to hunger and fullness."
        );
    }

    // Healthy sleep guide
    private void showSleepGuide() {

        showGuide(
                "Healthy Sleep",

                "1. Maintain a consistent schedule\n" +
                        "Try to sleep and wake up at similar " +
                        "times each day.\n\n" +

                        "2. Create a comfortable environment\n" +
                        "Keep your sleeping area quiet, " +
                        "dark and comfortable.\n\n" +

                        "3. Reduce screen distractions\n" +
                        "Avoid stimulating activities close " +
                        "to bedtime.\n\n" +

                        "4. Develop a relaxing routine\n" +
                        "Try reading or other calming activities " +
                        "before sleeping.\n\n" +

                        "5. Prioritize sufficient rest\n" +
                        "Allow enough sleep for your age " +
                        "and individual needs."
        );
    }

    // Physical activity guide
    private void showActivityGuide() {

        showGuide(
                "Physical Activity",

                "1. Move regularly\n" +
                        "Include comfortable physical activity " +
                        "in your daily routine.\n\n" +

                        "2. Start gradually\n" +
                        "Choose activities that match " +
                        "your current abilities.\n\n" +

                        "3. Take movement breaks\n" +
                        "Avoid sitting continuously " +
                        "for long periods.\n\n" +

                        "4. Choose enjoyable activities\n" +
                        "Walking, dancing and recreational " +
                        "sports are possible options.\n\n" +

                        "5. Allow recovery\n" +
                        "Rest when needed and avoid " +
                        "pushing through pain."
        );
    }

    // Mental wellbeing guide
    private void showMentalGuide() {

        showGuide(
                "Mental Wellbeing",

                "1. Take regular breaks\n" +
                        "Give yourself time to recover " +
                        "during demanding activities.\n\n" +

                        "2. Set manageable goals\n" +
                        "Break overwhelming tasks " +
                        "into smaller steps.\n\n" +

                        "3. Stay connected\n" +
                        "Spend time with supportive " +
                        "friends and family.\n\n" +

                        "4. Make time for enjoyable activities\n" +
                        "Include hobbies and relaxation " +
                        "in your routine.\n\n" +

                        "5. Seek support when needed\n" +
                        "Speak with a qualified professional " +
                        "if emotional difficulties persist " +
                        "or interfere with daily life."
        );
    }

    // Display educational guide
    private void showGuide(String title, String content) {

        new AlertDialog.Builder(this)

                .setTitle(title)

                .setMessage(content)

                .setPositiveButton("Done", null)

                .show();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (preferences != null && !isFinishing()) {

            checkDate();
        }
    }
}
