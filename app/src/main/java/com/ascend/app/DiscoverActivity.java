
package com.ascend.app;

import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

public class DiscoverActivity extends AppCompatActivity {

    private final String[] inspirations = {

            "Small steps today create a stronger tomorrow.",

            "Progress matters more than perfection.",

            "Consistency turns small efforts into lasting results.",

            "Your future is shaped by what you do today.",

            "Every challenge is an opportunity to learn.",

            "Rest, refocus and begin again.",

            "Build habits that your future self will appreciate.",

            "You do not have to finish everything today.",

            "Focus on what you can control.",

            "Growth takes patience, practice and persistence."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_discover);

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

        // Return to Dashboard
        findViewById(R.id.backButton)
                .setOnClickListener(view -> finish());

        // Educational categories
        findViewById(R.id.productivityCard)
                .setOnClickListener(view ->
                        showProductivity());

        findViewById(R.id.personalGrowthCard)
                .setOnClickListener(view ->
                        showPersonalGrowth());

        findViewById(R.id.mindsetCard)
                .setOnClickListener(view ->
                        showMindset());

        findViewById(R.id.learningCard)
                .setOnClickListener(view ->
                        showLearning());

        // Module navigation
        findViewById(R.id.wellnessButton)
                .setOnClickListener(view ->
                        openModule("WellnessActivity"));

      findViewById(R.id.focusButton)
                .setOnClickListener(view ->
                        openModule("FocusActivity"));

        updateDailyInspiration();
    }

    // Display a different inspiration each day
    private void updateDailyInspiration() {

        Calendar calendar = Calendar.getInstance();

        int day = calendar.get(Calendar.DAY_OF_YEAR);

        int index = (day - 1) % inspirations.length;

        TextView inspirationText =
                findViewById(R.id.inspirationText);

        inspirationText.setText(inspirations[index]);
    }

    // Productivity guidance
    private void showProductivity() {

        showGuide(
                "Productivity",

                "1. Prioritize important tasks\n" +
                        "Choose your three most important tasks " +
                        "before starting your day.\n\n" +

                        "2. Use time blocking\n" +
                        "Assign specific periods to studying, " +
                        "working and resting.\n\n" +

                        "3. Try the Pomodoro technique\n" +
                        "Work for 25 minutes, followed by " +
                        "a short five-minute break.\n\n" +

                        "4. Reduce distractions\n" +
                        "Silence unnecessary notifications and " +
                        "focus on one task at a time.\n\n" +

                        "5. Review your progress\n" +
                        "Reflect on completed tasks and plan " +
                        "improvements for tomorrow."
        );
    }

    // Personal growth guidance
    private void showPersonalGrowth() {

        showGuide(
                "Personal Growth",

                "1. Start small\n" +
                        "Choose manageable habits that you " +
                        "can repeat consistently.\n\n" +

                        "2. Set realistic goals\n" +
                        "Make your goals specific, measurable " +
                        "and achievable.\n\n" +

                        "3. Track your habits\n" +
                        "Use daily routines to observe " +
                        "your progress over time.\n\n" +

                        "4. Learn from mistakes\n" +
                        "Identify what went wrong and " +
                        "adjust your approach.\n\n" +

                        "5. Celebrate improvement\n" +
                        "Recognize small achievements " +
                        "instead of waiting for perfection."
        );
    }

    // Mindset guidance
    private void showMindset() {

        showGuide(
                "Mindset",

                "1. Develop a growth mindset\n" +
                        "Remember that skills can improve " +
                        "through practice and feedback.\n\n" +

                        "2. Focus on what you can control\n" +
                        "Direct your effort toward your own " +
                        "actions and decisions.\n\n" +

                        "3. Avoid unhealthy comparisons\n" +
                        "Measure progress against your " +
                        "previous abilities.\n\n" +

                        "4. Practice gratitude\n" +
                        "Reflect on positive experiences " +
                        "and supportive people.\n\n" +

                        "5. Allow yourself to rest\n" +
                        "Recovery is an important part " +
                        "of sustainable progress."
        );
    }

    // Learning guidance
    private void showLearning() {

        showGuide(
                "Learning",

                "1. Active recall\n" +
                        "Test yourself without looking " +
                        "at your notes.\n\n" +

                        "2. Spaced repetition\n" +
                        "Review information at increasing " +
                        "intervals to improve retention.\n\n" +

                        "3. Explain what you learn\n" +
                        "Describe a topic in simple words " +
                        "to check your understanding.\n\n" +

                        "4. Practice regularly\n" +
                        "Apply knowledge through exercises " +
                        "and practical projects.\n\n" +

                        "5. Review mistakes\n" +
                        "Understand incorrect answers " +
                        "and practice difficult topics."
        );
    }

    // Display educational content
    private void showGuide(String title, String content) {

        new AlertDialog.Builder(this)

                .setTitle(title)

                .setMessage(content)

                .setPositiveButton("Done", null)

                .show();
    }

    // Open available modules without missing-class errors
    private void openModule(String activityName) {

        try {

            Class<?> activityClass = Class.forName(
                    getPackageName() + "." + activityName
            );

            Intent intent = new Intent(
                    this,
                    activityClass
            );

            startActivity(intent);

        } catch (ClassNotFoundException |
                 android.content.ActivityNotFoundException e) {

            Toast.makeText(
                    this,
                    "This module is awaiting integration.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onResume() {

        super.onResume();

        updateDailyInspiration();
    }
}
