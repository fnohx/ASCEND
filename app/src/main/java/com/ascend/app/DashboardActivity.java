
package com.ascend.app;

import android.os.Bundle;
import android.graphics.Color;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

public class DashboardActivity extends AppCompatActivity {

    // Database connection
    private DatabaseHelper databaseHelper;

    // Daily Flow graph
    private DailyFlowView dailyFlowView;

    // Growth Tree
    private ImageView growthTreeImage;

    // Task completion status
    private boolean studyDone = false;
    private boolean exerciseDone = false;
    private boolean readingDone = false;

    // Dashboard elements
    private TextView progressPercentage;
    private TextView taskCount;
    private TextView progressMessage;
    private ProgressBar dailyProgressBar;

    private TextView checkStudy;
    private TextView checkExercise;
    private TextView checkReading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

        // Update greeting
        updateGreeting();

        // Prevent system bar overlap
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

        // Connect Java with XML
        progressPercentage = findViewById(R.id.progressPercentage);
        taskCount = findViewById(R.id.taskCount);
        progressMessage = findViewById(R.id.progressMessage);
        dailyProgressBar = findViewById(R.id.dailyProgressBar);

        checkStudy = findViewById(R.id.checkStudy);
        checkExercise = findViewById(R.id.checkExercise);
        checkReading = findViewById(R.id.checkReading);

        // Connect Daily Flow graph
        dailyFlowView = findViewById(R.id.dailyFlowView);

        // Connect Growth Tree
        growthTreeImage = findViewById(R.id.growthTreeImage);

        // Connect to SQLite database
        databaseHelper = new DatabaseHelper(this);

        // Create today's tasks
        databaseHelper.addTask("Study");
        databaseHelper.addTask("Exercise");
        databaseHelper.addTask("Reading");

        // Retrieve saved task status
        studyDone = databaseHelper.isTaskCompleted("Study");
        exerciseDone = databaseHelper.isTaskCompleted("Exercise");
        readingDone = databaseHelper.isTaskCompleted("Reading");

        // Study task
        findViewById(R.id.taskStudy).setOnClickListener(view -> {

            studyDone = !studyDone;

            databaseHelper.updateTask("Study", studyDone);

            updateProgress();
        });

        // Exercise task
        findViewById(R.id.taskExercise).setOnClickListener(view -> {

            exerciseDone = !exerciseDone;

            databaseHelper.updateTask("Exercise", exerciseDone);

            updateProgress();
        });

        // Reading task
        findViewById(R.id.taskReading).setOnClickListener(view -> {

            readingDone = !readingDone;

            databaseHelper.updateTask("Reading", readingDone);

            updateProgress();
        });

        updateProgress();
    }

    // Dynamic greeting
    private void updateGreeting() {

        TextView greetingText =
                findViewById(R.id.greetingText);

        Calendar calendar = Calendar.getInstance();

        int hour = calendar.get(Calendar.HOUR_OF_DAY);

        if (hour >= 5 && hour < 12) {

            greetingText.setText("Good morning.");

        } else if (hour >= 12 && hour < 17) {

            greetingText.setText("Good afternoon.");

        } else if (hour >= 17 && hour < 21) {

            greetingText.setText("Good evening.");

        } else {

            greetingText.setText("Good night.");
        }
    }

    // Calculate and update daily progress
    private void updateProgress() {

        int completedTasks = 0;

        if (studyDone) {
            completedTasks++;
        }

        if (exerciseDone) {
            completedTasks++;
        }

        if (readingDone) {
            completedTasks++;
        }

        // Calculate percentage
        int progress = Math.round(completedTasks * 100f / 3);

        // Update dashboard
        progressPercentage.setText(progress + "%");
        dailyProgressBar.setProgress(progress);
        taskCount.setText(completedTasks + "/3 COMPLETED");

        // Update task indicators
        updateCheck(checkStudy, studyDone);
        updateCheck(checkExercise, exerciseDone);
        updateCheck(checkReading, readingDone);

        // Motivational message
        if (completedTasks == 0) {
            progressMessage.setText(
                    "Every journey begins with a small step."
            );
        } else if (completedTasks == 3) {
            progressMessage.setText(
                    "Great work! Daily goal completed."
            );
        } else {
            progressMessage.setText(
                    "You're making progress. Keep growing."
            );
        }

        // Refresh Daily Flow graph
        dailyFlowView.refreshData();

        // Update Growth Tree
        updateGrowthTree(completedTasks);
    }

    // Change tree according to completed tasks
    private void updateGrowthTree(int completedTasks) {

        if (completedTasks == 0) {

            growthTreeImage.setImageResource(
                    R.drawable.ic_seedling
            );

            growthTreeImage.setContentDescription(
                    "Seedling"
            );

        } else if (completedTasks == 1) {

            growthTreeImage.setImageResource(
                    R.drawable.ic_sapling
            );

            growthTreeImage.setContentDescription(
                    "Sapling"
            );

        } else if (completedTasks == 2) {

            growthTreeImage.setImageResource(
                    R.drawable.ic_growing_tree
            );

            growthTreeImage.setContentDescription(
                    "Growing tree"
            );

        } else {

            growthTreeImage.setImageResource(
                    R.drawable.ic_mature_tree
            );

            growthTreeImage.setContentDescription(
                    "Mature tree"
            );
        }
    }

    // Update task check marks
    private void updateCheck(TextView check, boolean completed) {

        if (completed) {
            check.setText("✓");
            check.setTextColor(Color.parseColor("#496D56"));
        } else {
            check.setText("○");
            check.setTextColor(Color.parseColor("#87978B"));
        }
    }

    // Refresh greeting when returning to dashboard
    @Override
    protected void onResume() {
        super.onResume();

        updateGreeting();
    }

    // Close database connection
    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}
