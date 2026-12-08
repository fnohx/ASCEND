
package com.ascend.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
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
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.ArrayList;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private TextView progressPercentage;
    private TextView taskCount;
    private TextView progressMessage;
    private TextView focusTaskCount;
    private TextView emptyTaskMessage;

    private ProgressBar dailyProgressBar;
    private LinearLayout taskContainer;
    private DailyFlowView dailyFlowView;
    private ImageView growthTreeImage;

    private final ArrayList<Task> tasks = new ArrayList<>();

    private String displayedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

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
        progressPercentage =
                findViewById(R.id.progressPercentage);

        taskCount =
                findViewById(R.id.taskCount);

        progressMessage =
                findViewById(R.id.progressMessage);

        dailyProgressBar =
                findViewById(R.id.dailyProgressBar);

        focusTaskCount =
                findViewById(R.id.focusTaskCount);

        emptyTaskMessage =
                findViewById(R.id.emptyTaskMessage);

        taskContainer =
                findViewById(R.id.taskContainer);

        dailyFlowView =
                findViewById(R.id.dailyFlowView);

        growthTreeImage =
                findViewById(R.id.growthTreeImage);

        databaseHelper = new DatabaseHelper(this);

        findViewById(R.id.addTaskButton)
                .setOnClickListener(view ->
                        showTaskDialog(null));

        findViewById(R.id.manageRoutineButton)
                .setOnClickListener(view -> {
                    startActivity(new android.content.Intent(
                            DashboardActivity.this,
                            RoutineActivity.class
                    ));
                });
        findViewById(R.id.viewHistoryButton).setOnClickListener(view -> {
            startActivity(new android.content.Intent(
                    DashboardActivity.this,
                    HistoryActivity.class
            ));
        });

        findViewById(R.id.regainButton).setOnClickListener(view -> {
            startActivity(new android.content.Intent(
                    DashboardActivity.this,
                    RegainActivity.class
            ));
        });

    }

    // Load today's tasks
    private void loadTasks() {

        displayedDate = databaseHelper.getTodayDate();

        // Generate today's recurring tasks
        databaseHelper.generateTodayTasks();

        tasks.clear();

        Cursor cursor = databaseHelper.getTodayTasks();

        try {

            while (cursor.moveToNext()) {

                int id = cursor.getInt(0);

                String name = cursor.getString(1);

                String duration = cursor.getString(2);

                boolean completed = cursor.getInt(3) == 1;

                String scheduledTime = cursor.getString(4);

                int routineId = cursor.getInt(5);

                Task task = new Task(
                        id,
                        name,
                        duration,
                        completed,
                        scheduledTime,
                        routineId
                );

                tasks.add(task);
            }

        } finally {

            cursor.close();
        }

        displayTasks();
        updateProgress();
    }

    // Display tasks dynamically
    private void displayTasks() {

        taskContainer.removeAllViews();

        emptyTaskMessage.setVisibility(
                tasks.isEmpty() ?
                        View.VISIBLE : View.GONE
        );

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

            taskName.setText(task.getName());

            // Display time, duration and repeat status
            String details = "";

            if (task.getScheduledTime() != null &&
                    !task.getScheduledTime().isEmpty()) {

                details = formatTime(
                        task.getScheduledTime()
                );
            }

            if (task.getDuration() != null &&
                    !task.getDuration().isEmpty()) {

                if (!details.isEmpty()) {
                    details += " • ";
                }

                details += task.getDuration();
            }

            if (task.isRecurring()) {

                if (!details.isEmpty()) {
                    details += " • ";
                }

                details += "Repeating";
            }

            taskDuration.setText(details);

            taskDuration.setVisibility(
                    details.isEmpty() ?
                            View.GONE : View.VISIBLE
            );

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

            editButton.setOnClickListener(view ->
                    showTaskDialog(task));

            deleteButton.setOnClickListener(view ->
                    confirmDelete(task));

            taskContainer.addView(taskView);
        }
    }

    // Add or edit scheduled task
    private void showTaskDialog(Task task) {

        boolean isEditing = task != null;

        String dialogDate = databaseHelper.getTodayDate();

        if (!dialogDate.equals(displayedDate)) {

            loadTasks();
            return;
        }

        View layout = getLayoutInflater().inflate(
                R.layout.dialog_task,
                null
        );

        EditText nameInput =
                layout.findViewById(R.id.taskNameInput);

        EditText durationInput =
                layout.findViewById(R.id.taskDurationInput);

        Button dateButton =
                layout.findViewById(R.id.taskDateButton);

        Button timeButton =
                layout.findViewById(R.id.taskTimeButton);

        TextView clearTimeButton =
                layout.findViewById(R.id.clearTimeButton);

        RadioGroup repeatGroup =
                layout.findViewById(R.id.repeatGroup);

        LinearLayout weekdaysContainer =
                layout.findViewById(R.id.weekdaysContainer);

        CheckBox monday =
                layout.findViewById(R.id.dayMonday);

        CheckBox tuesday =
                layout.findViewById(R.id.dayTuesday);

        CheckBox wednesday =
                layout.findViewById(R.id.dayWednesday);

        CheckBox thursday =
                layout.findViewById(R.id.dayThursday);

        CheckBox friday =
                layout.findViewById(R.id.dayFriday);

        CheckBox saturday =
                layout.findViewById(R.id.daySaturday);

        CheckBox sunday =
                layout.findViewById(R.id.daySunday);

        // Selected date and time
        final String[] selectedDate = {
                databaseHelper.getTodayDate()
        };

        final String[] selectedTime = {""};

        Calendar selectedCalendar = Calendar.getInstance();

        repeatGroup.check(R.id.repeatOnce);

        dateButton.setText("Today");

        // Open date picker
        dateButton.setOnClickListener(view -> {

            DatePickerDialog picker =
                    new DatePickerDialog(
                            this,
                            (datePicker, year, month, day) -> {

                                selectedCalendar.set(
                                        year,
                                        month,
                                        day
                                );

                                selectedDate[0] = String.format(
                                        Locale.US,
                                        "%04d-%02d-%02d",
                                        year,
                                        month + 1,
                                        day
                                );

                                dateButton.setText(
                                        selectedDate[0].equals(
                                                databaseHelper.getTodayDate()
                                        ) ?
                                                "Today" :
                                                selectedDate[0]
                                );
                            },
                            selectedCalendar.get(Calendar.YEAR),
                            selectedCalendar.get(Calendar.MONTH),
                            selectedCalendar.get(Calendar.DAY_OF_MONTH)
                    );

            Calendar minimumDate = Calendar.getInstance();

            minimumDate.set(Calendar.HOUR_OF_DAY, 0);
            minimumDate.set(Calendar.MINUTE, 0);
            minimumDate.set(Calendar.SECOND, 0);
            minimumDate.set(Calendar.MILLISECOND, 0);

            picker.getDatePicker().setMinDate(
                    minimumDate.getTimeInMillis()
            );

            picker.show();
        });

        // Open time picker
        timeButton.setOnClickListener(view -> {

            Calendar calendar = Calendar.getInstance();

            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            if (!selectedTime[0].isEmpty()) {

                String[] parts = selectedTime[0].split(":");

                hour = Integer.parseInt(parts[0]);
                minute = Integer.parseInt(parts[1]);
            }

            TimePickerDialog picker =
                    new TimePickerDialog(
                            this,
                            (timePicker, selectedHour,
                             selectedMinute) -> {

                                selectedTime[0] = String.format(
                                        Locale.US,
                                        "%02d:%02d:00",
                                        selectedHour,
                                        selectedMinute
                                );

                                timeButton.setText(
                                        formatTime(selectedTime[0])
                                );
                            },
                            hour,
                            minute,
                            false
                    );

            picker.show();
        });

        // Remove scheduled time
        clearTimeButton.setOnClickListener(view -> {

            selectedTime[0] = "";

            timeButton.setText("Select time");
        });

        // Show weekdays only for custom repetition
        repeatGroup.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    weekdaysContainer.setVisibility(
                            checkedId == R.id.repeatCustom ?
                                    View.VISIBLE : View.GONE
                    );
                }
        );

        // Fill existing task information
        if (isEditing) {

            nameInput.setText(task.getName());

            durationInput.setText(task.getDuration());

            if (task.getScheduledTime() != null) {

                selectedTime[0] = task.getScheduledTime();
            }

            if (!selectedTime[0].isEmpty()) {

                timeButton.setText(
                        formatTime(selectedTime[0])
                );
            }

            // Dashboard editing affects today only
            dateButton.setEnabled(false);

            repeatGroup.setVisibility(View.GONE);

            weekdaysContainer.setVisibility(View.GONE);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)

                .setTitle(
                        isEditing ?
                                "Edit today's task" :
                                "Add task"
                )

                .setView(layout)

                .setNegativeButton("Cancel", null)

                .setPositiveButton(
                        isEditing ? "Save" : "Add",
                        null
                )

                .create();

        dialog.show();

        // Validate and save
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {

                    if (!dialogDate.equals(
                            databaseHelper.getTodayDate())) {

                        dialog.dismiss();
                        loadTasks();

                        showMessage("A new day has started.");

                        return;
                    }

                    String name = nameInput.getText()
                            .toString().trim();

                    String duration = durationInput.getText()
                            .toString().trim();

                    if (name.isEmpty()) {

                        nameInput.setError(
                                "Enter a task name"
                        );

                        return;
                    }

                    boolean success;

                    if (isEditing) {

                        success = databaseHelper.editTask(
                                task.getId(),
                                name,
                                duration,
                                selectedTime[0]
                        );

                    } else {

                        int repeatOption =
                                repeatGroup.getCheckedRadioButtonId();

                        if (repeatOption == R.id.repeatOnce) {

                            success = databaseHelper.addTask(
                                    name,
                                    duration,
                                    selectedTime[0],
                                    selectedDate[0]
                            );

                        } else {

                            String repeatDays = "";

                            if (repeatOption == R.id.repeatDaily) {

                                repeatDays = "1234567";

                            } else {

                                if (sunday.isChecked()) {
                                    repeatDays += "1";
                                }

                                if (monday.isChecked()) {
                                    repeatDays += "2";
                                }

                                if (tuesday.isChecked()) {
                                    repeatDays += "3";
                                }

                                if (wednesday.isChecked()) {
                                    repeatDays += "4";
                                }

                                if (thursday.isChecked()) {
                                    repeatDays += "5";
                                }

                                if (friday.isChecked()) {
                                    repeatDays += "6";
                                }

                                if (saturday.isChecked()) {
                                    repeatDays += "7";
                                }
                            }

                            if (repeatDays.isEmpty()) {

                                showMessage(
                                        "Select at least one weekday."
                                );

                                return;
                            }

                            // Prevent duplicate active routine names
                            Cursor routines =
                                    databaseHelper.getRoutines();

                            boolean duplicate = false;

                            try {

                                int nameColumn =
                                        routines.getColumnIndexOrThrow(
                                                "task_name"
                                        );

                                while (routines.moveToNext()) {

                                    if (name.equalsIgnoreCase(
                                            routines.getString(nameColumn))) {

                                        duplicate = true;
                                        break;
                                    }
                                }

                            } finally {

                                routines.close();
                            }

                            if (duplicate) {

                                nameInput.setError(
                                        "A routine with this name already exists."
                                );

                                return;
                            }

                            // Avoid conflicts with today's tasks
                            if (selectedDate[0].equals(
                                    databaseHelper.getTodayDate()) &&
                                    repeatDays.contains(
                                            String.valueOf(
                                                    databaseHelper.getCurrentDay()
                                            )
                                    )) {

                                for (Task existingTask : tasks) {

                                    if (name.equals(
                                            existingTask.getName())) {

                                        nameInput.setError(
                                                "A task with this name already exists today."
                                        );

                                        return;
                                    }
                                }
                            }

                            long routineId =
                                    databaseHelper.addRoutine(
                                            name,
                                            duration,
                                            selectedTime[0],
                                            selectedDate[0],
                                            repeatDays
                                    );

                            success = routineId != -1;
                        }
                    }

                    if (success) {

                        dialog.dismiss();

                        loadTasks();

                        if (isEditing) {

                            showMessage("Task updated");

                        } else if (
                                repeatGroup.getCheckedRadioButtonId()
                                        != R.id.repeatOnce) {

                            showMessage("Routine saved");

                        } else if (!selectedDate[0].equals(
                                databaseHelper.getTodayDate())) {

                            showMessage(
                                    "Task scheduled for " +
                                            selectedDate[0]
                            );

                        } else {

                            showMessage("Task added");
                        }

                    } else {

                        nameInput.setError(
                                "Could not save. Check for duplicate names."
                        );
                    }
                });
    }

    // Confirm task deletion
    private void confirmDelete(Task task) {

        String dialogDate = displayedDate;

        if (task.isRecurring()) {

            new AlertDialog.Builder(this)

                    .setTitle("Remove recurring task?")

                    .setMessage(
                            "Skip \"" + task.getName() +
                                    "\" today or stop the routine completely?"
                    )

                    .setNegativeButton("Cancel", null)

                    .setNeutralButton(
                            "Skip today",
                            (dialog, which) -> {

                                if (!dialogDate.equals(
                                        databaseHelper.getTodayDate())) {

                                    loadTasks();
                                    return;
                                }

                                databaseHelper.skipRoutineToday(
                                        task.getRoutineId(),
                                        task.getId()
                                );

                                loadTasks();

                                showMessage("Task skipped today");
                            }
                    )

                    .setPositiveButton(
                            "Stop routine",
                            (dialog, which) -> {

                                if (!dialogDate.equals(
                                        databaseHelper.getTodayDate())) {

                                    loadTasks();
                                    return;
                                }

                                databaseHelper.deleteRoutine(
                                        task.getRoutineId()
                                );

                                databaseHelper.deleteTask(
                                        task.getId()
                                );

                                loadTasks();

                                showMessage("Routine stopped");
                            }
                    )

                    .show();

        } else {

            new AlertDialog.Builder(this)

                    .setTitle("Delete task?")

                    .setMessage(
                            "Delete \"" + task.getName() + "\"?"
                    )

                    .setNegativeButton("Cancel", null)

                    .setPositiveButton(
                            "Delete",
                            (dialog, which) -> {

                                if (!dialogDate.equals(
                                        databaseHelper.getTodayDate())) {

                                    loadTasks();
                                    return;
                                }

                                databaseHelper.deleteTask(
                                        task.getId()
                                );

                                loadTasks();

                                showMessage("Task deleted");
                            }
                    )

                    .show();
        }
    }

    // Convert database time to readable time
    private String formatTime(String time) {

        if (time == null || time.isEmpty()) {
            return "";
        }

        try {

            String[] parts = time.split(":");

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            String period = hour >= 12 ? "PM" : "AM";

            int displayHour = hour % 12;

            if (displayHour == 0) {
                displayHour = 12;
            }

            return String.format(
                    Locale.US,
                    "%d:%02d %s",
                    displayHour,
                    minute,
                    period
            );

        } catch (Exception e) {

            return time;
        }
    }

    // Update dashboard progress
    private void updateProgress() {

        int totalTasks = databaseHelper.getTotalTasks(
                databaseHelper.getTodayDate()
        );

        int completedTasks =
                databaseHelper.getCompletedTasks();

        int progress =
                databaseHelper.getTodayProgress();

        progressPercentage.setText(progress + "%");

        dailyProgressBar.setProgress(progress);

        taskCount.setText(
                completedTasks + "/" +
                        totalTasks + " COMPLETED"
        );

        focusTaskCount.setText(
                totalTasks +
                        (totalTasks == 1 ? " TASK" : " TASKS")
        );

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

        dailyFlowView.refreshData();

        updateGrowthTree(
                progress,
                totalTasks > 0 &&
                        completedTasks == totalTasks
        );
    }

    // Update Growth Tree
    private void updateGrowthTree(
            int progress,
            boolean allCompleted
    ) {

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

    // Strike through completed tasks
    private void updateTaskAppearance(
            TextView taskName,
            boolean completed
    ) {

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

    // Display short messages
    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    // Refresh when returning to dashboard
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