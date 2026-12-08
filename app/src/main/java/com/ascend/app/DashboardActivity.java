
package com.ascend.app;

import android.os.Bundle;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Paint;
import android.view.View;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import android.text.InputType;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.ArrayList;

public class DashboardActivity extends AppCompatActivity {

    // Database
    private DatabaseHelper databaseHelper;

    // Dashboard elements
    private TextView progressPercentage;
    private TextView taskCount;
    private TextView progressMessage;
    private TextView focusTaskCount;
    private TextView emptyTaskMessage;
    private ProgressBar dailyProgressBar;

    // Dynamic task container
    private LinearLayout taskContainer;

    // Daily Flow graph
    private DailyFlowView dailyFlowView;

    // Growth Tree
    private ImageView growthTreeImage;

    // List of tasks
    private final ArrayList<Task> tasks = new ArrayList<>();

    // Date of currently displayed tasks
    private String displayedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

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

        // Connect dashboard elements
        progressPercentage = findViewById(R.id.progressPercentage);
        taskCount = findViewById(R.id.taskCount);
        progressMessage = findViewById(R.id.progressMessage);
        dailyProgressBar = findViewById(R.id.dailyProgressBar);

        focusTaskCount = findViewById(R.id.focusTaskCount);
        emptyTaskMessage = findViewById(R.id.emptyTaskMessage);
        taskContainer = findViewById(R.id.taskContainer);

        dailyFlowView = findViewById(R.id.dailyFlowView);
        growthTreeImage = findViewById(R.id.growthTreeImage);

        // Connect SQLite database
        databaseHelper = new DatabaseHelper(this);
        // Open Focus Timer
        findViewById(R.id.openFocusButton)
                .setOnClickListener(view -> {

                    Intent intent = new Intent(
                            DashboardActivity.this,
                            FocusActivity.class
                    );

                    startActivity(intent);
                });
        // Add task button
        findViewById(R.id.addTaskButton).setOnClickListener(view -> {

            showTaskDialog(null);

        });
    }

    // Load tasks from SQLite
    private void loadTasks() {

        displayedDate = databaseHelper.getTodayDate();

        tasks.clear();

        Cursor cursor = databaseHelper.getTodayTasks();

        while (cursor.moveToNext()) {

            int id = cursor.getInt(0);
            String name = cursor.getString(1);
            String duration = cursor.getString(2);
            boolean completed = cursor.getInt(3) == 1;

            Task task = new Task(
                    id,
                    name,
                    duration,
                    completed
            );

            tasks.add(task);
        }

        cursor.close();

        displayTasks();
        updateProgress();
    }

    // Display all tasks dynamically
    private void displayTasks() {

        taskContainer.removeAllViews();

        if (tasks.isEmpty()) {

            emptyTaskMessage.setVisibility(View.VISIBLE);

        } else {

            emptyTaskMessage.setVisibility(View.GONE);
        }

        for (Task task : tasks) {

            View taskView = getLayoutInflater().inflate(
                    R.layout.item_task,
                    taskContainer,
                    false
            );

            TextView taskName =
                    taskView.findViewById(R.id.taskName);

            TextView taskDuration =
                    taskView.findViewById(R.id.taskDuration);

            CheckBox taskCheckBox =
                    taskView.findViewById(R.id.taskCheckBox);

            ImageButton editButton =
                    taskView.findViewById(R.id.editTaskButton);

            ImageButton deleteButton =
                    taskView.findViewById(R.id.deleteTaskButton);

            // Display task name
            taskName.setText(task.getName());

            // Display duration if available
            if (task.getDuration() == null ||
                    task.getDuration().isEmpty()) {

                taskDuration.setVisibility(View.GONE);

            } else {

                taskDuration.setText(task.getDuration());
                taskDuration.setVisibility(View.VISIBLE);
            }

            // Display completion status
            taskCheckBox.setChecked(task.isCompleted());

            updateTaskAppearance(
                    taskName,
                    task.isCompleted()
            );

            // Complete or uncomplete task
            taskCheckBox.setOnCheckedChangeListener(
                    (button, isChecked) -> {

                        if (!displayedDate.equals(
                                databaseHelper.getTodayDate())) {

                            loadTasks();
                            return;
                        }

                        databaseHelper.updateTask(
                                task.getId(),
                                isChecked
                        );

                        task.setCompleted(isChecked);

                        updateTaskAppearance(
                                taskName,
                                isChecked
                        );

                        updateProgress();
                    }
            );

            // Edit task
            editButton.setOnClickListener(view -> {

                showTaskDialog(task);

            });

            // Delete task
            deleteButton.setOnClickListener(view -> {

                confirmDelete(task);

            });

            // Add row to dashboard
            taskContainer.addView(taskView);
        }
    }

    // Add or edit task dialog
    private void showTaskDialog(Task task) {

        boolean isEditing = task != null;

        String dialogDate = databaseHelper.getTodayDate();

        if (!dialogDate.equals(displayedDate)) {

            loadTasks();
            return;
        }

        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dpToPx(24),
                dpToPx(12),
                dpToPx(24),
                dpToPx(8)
        );

        // Task name input
        EditText nameInput = new EditText(this);

        nameInput.setHint("Task name");

        nameInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        nameInput.setSingleLine(true);

        // Duration input
        EditText durationInput = new EditText(this);

        durationInput.setHint("Duration (optional)");

        durationInput.setSingleLine(true);

        layout.addView(nameInput);
        layout.addView(durationInput);

        // Fill existing values when editing
        if (isEditing) {

            nameInput.setText(task.getName());
            durationInput.setText(task.getDuration());
        }

        AlertDialog dialog = new AlertDialog.Builder(this)

                .setTitle(
                        isEditing ? "Edit task" : "Add task"
                )

                .setView(layout)

                .setNegativeButton("Cancel", null)

                .setPositiveButton(
                        isEditing ? "Save" : "Add",
                        null
                )

                .create();

        dialog.show();

        // Validate and save task
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {

                    if (!dialogDate.equals(
                            databaseHelper.getTodayDate())) {

                        dialog.dismiss();
                        loadTasks();

                        Toast.makeText(
                                this,
                                "A new day has started.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    String name = nameInput.getText()
                            .toString().trim();

                    String duration = durationInput.getText()
                            .toString().trim();

                    if (name.isEmpty()) {

                        nameInput.setError("Enter a task name");
                        return;
                    }

                    boolean success;

                    if (isEditing) {

                        success = databaseHelper.editTask(
                                task.getId(),
                                name,
                                duration
                        );

                    } else {

                        success = databaseHelper.addTask(
                                name,
                                duration
                        );
                    }

                    if (success) {

                        dialog.dismiss();

                        loadTasks();

                        Toast.makeText(
                                this,
                                isEditing ?
                                        "Task updated" :
                                        "Task added",
                                Toast.LENGTH_SHORT
                        ).show();

                    } else {

                        nameInput.setError(
                                "Task could not be saved. Check for duplicate names."
                        );
                    }
                });
    }

    // Confirm before deleting a task
    private void confirmDelete(Task task) {

        String dialogDate = displayedDate;

        new AlertDialog.Builder(this)

                .setTitle("Delete task?")

                .setMessage(
                        "Delete \"" + task.getName() + "\"?"
                )

                .setNegativeButton("Cancel", null)

                .setPositiveButton("Delete", (dialog, which) -> {

                    if (!dialogDate.equals(
                            databaseHelper.getTodayDate())) {

                        loadTasks();
                        return;
                    }

                    databaseHelper.deleteTask(task.getId());

                    loadTasks();

                    Toast.makeText(
                            this,
                            "Task deleted",
                            Toast.LENGTH_SHORT
                    ).show();

                })

                .show();
    }

    // Calculate daily progress dynamically
    private void updateProgress() {

        int totalTasks = databaseHelper.getTotalTasks(
                databaseHelper.getTodayDate()
        );

        int completedTasks =
                databaseHelper.getCompletedTasks();

        int progress = databaseHelper.getTodayProgress();

        // Update percentage
        progressPercentage.setText(progress + "%");

        dailyProgressBar.setProgress(progress);

        // Update completed task count
        taskCount.setText(
                completedTasks + "/" +
                        totalTasks + " COMPLETED"
        );

        // Update focus task count
        focusTaskCount.setText(
                totalTasks + (totalTasks == 1 ? " TASK" : " TASKS")
        );

        // Motivational messages
        if (totalTasks == 0) {

            progressMessage.setText(
                    "Add a task to begin your journey."
            );

        } else if (completedTasks == 0) {

            progressMessage.setText(
                    "Every journey begins with a small step."
            );

        } else if (completedTasks == totalTasks) {

            progressMessage.setText(
                    "Great work! Daily goal completed."
            );

        } else {

            progressMessage.setText(
                    "You're making progress. Keep growing."
            );
        }

        // Refresh graph
        dailyFlowView.refreshData();

        // Update Growth Tree
        updateGrowthTree(progress, totalTasks > 0 &&
                completedTasks == totalTasks);
    }

    // Percentage-based Growth Tree
    private void updateGrowthTree(
            int progress, boolean allCompleted) {

        if (allCompleted) {

            growthTreeImage.setImageResource(
                    R.drawable.ic_mature_tree
            );

            growthTreeImage.setContentDescription(
                    "Mature tree"
            );

        } else if (progress >= 60) {

            growthTreeImage.setImageResource(
                    R.drawable.ic_growing_tree
            );

            growthTreeImage.setContentDescription(
                    "Growing tree"
            );

        } else if (progress >= 25) {

            growthTreeImage.setImageResource(
                    R.drawable.ic_sapling
            );

            growthTreeImage.setContentDescription(
                    "Sapling"
            );

        } else {

            growthTreeImage.setImageResource(
                    R.drawable.ic_seedling
            );

            growthTreeImage.setContentDescription(
                    "Seedling"
            );
        }
    }

    // Strike through completed task names
    private void updateTaskAppearance(
            TextView taskName,
            boolean completed) {

        if (completed) {

            taskName.setPaintFlags(
                    taskName.getPaintFlags() |
                            Paint.STRIKE_THRU_TEXT_FLAG
            );

        } else {

            taskName.setPaintFlags(
                    taskName.getPaintFlags() &
                            ~Paint.STRIKE_THRU_TEXT_FLAG
            );
        }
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

    // Convert dp to pixels
    private int dpToPx(int dp) {

        return Math.round(
                dp * getResources()
                        .getDisplayMetrics().density
        );
    }

    // Refresh dashboard when returning
    @Override
    protected void onResume() {

        super.onResume();

        updateGreeting();

        if (databaseHelper != null) {

            loadTasks();
        }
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
