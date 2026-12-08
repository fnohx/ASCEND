
package com.ascend.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.Locale;

public class RoutineActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private LinearLayout routineContainer;
    private LinearLayout upcomingContainer;

    private TextView routineCount;
    private TextView upcomingCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_routine);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            bars.left, bars.top,
                            bars.right, bars.bottom
                    );

                    return insets;
                }
        );

        databaseHelper = new DatabaseHelper(this);

        routineContainer = findViewById(R.id.routineContainer);
        upcomingContainer = findViewById(R.id.upcomingContainer);

        routineCount = findViewById(R.id.routineCount);
        upcomingCount = findViewById(R.id.upcomingCount);

        findViewById(R.id.backButton)
                .setOnClickListener(v -> finish());

        findViewById(R.id.addRoutineButton)
                .setOnClickListener(v ->
                        showEditor(
                                0, false, "", "", "",
                                databaseHelper.getTodayDate(), ""
                        )
                );

        loadData();
    }

    // Load routines and future tasks
    private void loadData() {

        routineContainer.removeAllViews();
        upcomingContainer.removeAllViews();

        Cursor routines = databaseHelper.getRoutines();

        routineCount.setText(
                String.valueOf(routines.getCount())
        );

        try {

            while (routines.moveToNext()) {

                int id = routines.getInt(
                        routines.getColumnIndexOrThrow("id")
                );

                String name = read(routines, "task_name");
                String duration = read(routines, "duration");
                String time = read(routines, "scheduled_time");
                String date = read(routines, "start_date");
                String days = read(routines, "repeat_days");

                addRow(
                        routineContainer,
                        id, true, name, duration,
                        time, date, days
                );
            }

        } finally {
            routines.close();
        }

        Cursor upcoming = databaseHelper.getUpcomingTasks();

        upcomingCount.setText(
                String.valueOf(upcoming.getCount())
        );

        try {

            while (upcoming.moveToNext()) {

                int id = upcoming.getInt(
                        upcoming.getColumnIndexOrThrow("id")
                );

                addRow(
                        upcomingContainer,
                        id,
                        false,
                        read(upcoming, "task_name"),
                        read(upcoming, "duration"),
                        read(upcoming, "scheduled_time"),
                        read(upcoming, "task_date"),
                        ""
                );
            }

        } finally {
            upcoming.close();
        }

        if (routineContainer.getChildCount() == 0) {
            showEmpty(
                    routineContainer,
                    "No recurring routines yet."
            );
        }

        if (upcomingContainer.getChildCount() == 0) {
            showEmpty(
                    upcomingContainer,
                    "No upcoming tasks yet."
            );
        }
    }

    private String read(Cursor cursor, String column) {

        String value = cursor.getString(
                cursor.getColumnIndexOrThrow(column)
        );

        return value == null ? "" : value;
    }

    // Reuse existing task row layout
    private void addRow(
            LinearLayout container,
            int id,
            boolean recurring,
            String name,
            String duration,
            String time,
            String date,
            String days
    ) {

        View row = getLayoutInflater().inflate(
                R.layout.item_task, container, false
        );

        CheckBox checkBox = row.findViewById(
                R.id.taskCheckBox
        );

        checkBox.setVisibility(View.GONE);

        TextView nameText = row.findViewById(
                R.id.taskName
        );

        TextView detailsText = row.findViewById(
                R.id.taskDuration
        );

        ImageButton editButton = row.findViewById(
                R.id.editTaskButton
        );

        ImageButton deleteButton = row.findViewById(
                R.id.deleteTaskButton
        );

        nameText.setText(name);

        String details = formatTime(time);

        if (!duration.isEmpty()) {
            details += " • " + duration;
        }

        if (recurring) {
            details += "\n" + formatDays(days);
            details += "\nStarts: " + date;
        } else {
            details += "\nDate: " + date;
        }

        detailsText.setText(details);

        editButton.setOnClickListener(v ->
                showEditor(
                        id, recurring, name,
                        duration, time, date, days
                )
        );

        deleteButton.setOnClickListener(v ->
                confirmDelete(id, recurring, name)
        );

        container.addView(row);
    }

    private void showEmpty(
            LinearLayout container,
            String message
    ) {

        TextView text = new TextView(this);

        text.setText(message);
        text.setTextSize(14);
        text.setTextColor(0xFF879B83);
        text.setPadding(8, 16, 8, 16);

        container.addView(text);
    }

    // Convert stored time into readable format
    private String formatTime(String time) {

        if (time.isEmpty()) {
            return "Any time";
        }

        try {

            String[] parts = time.split(":");

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            return String.format(
                    Locale.US,
                    "%d:%02d %s",
                    hour % 12 == 0 ? 12 : hour % 12,
                    minute,
                    hour >= 12 ? "PM" : "AM"
            );

        } catch (Exception e) {
            return time;
        }
    }

    // Convert weekday numbers into names
    private String formatDays(String days) {

        String[] names = {
                "Sun", "Mon", "Tue", "Wed",
                "Thu", "Fri", "Sat"
        };

        if (days.length() == 7) {
            return "Every day";
        }

        StringBuilder result = new StringBuilder();

        for (int i = 1; i <= 7; i++) {

            if (days.contains(String.valueOf(i))) {

                if (result.length() > 0) {
                    result.append(", ");
                }

                result.append(names[i - 1]);
            }
        }

        return result.toString();
    }

    // Add or edit task using existing dialog
    private void showEditor(
            int id,
            boolean recurring,
            String name,
            String duration,
            String time,
            String date,
            String days
    ) {

        View view = getLayoutInflater().inflate(
                R.layout.dialog_task, null
        );

        EditText nameInput = view.findViewById(
                R.id.taskNameInput
        );

        EditText durationInput = view.findViewById(
                R.id.taskDurationInput
        );

        Button dateButton = view.findViewById(
                R.id.taskDateButton
        );

        Button timeButton = view.findViewById(
                R.id.taskTimeButton
        );

        TextView clearTime = view.findViewById(
                R.id.clearTimeButton
        );

        RadioGroup repeatGroup = view.findViewById(
                R.id.repeatGroup
        );

        View weekdays = view.findViewById(
                R.id.weekdaysContainer
        );

        CheckBox[] dayBoxes = {
                view.findViewById(R.id.daySunday),
                view.findViewById(R.id.dayMonday),
                view.findViewById(R.id.dayTuesday),
                view.findViewById(R.id.dayWednesday),
                view.findViewById(R.id.dayThursday),
                view.findViewById(R.id.dayFriday),
                view.findViewById(R.id.daySaturday)
        };

        final String[] selectedDate = {date};
        final String[] selectedTime = {time};

        nameInput.setText(name);
        durationInput.setText(duration);

        dateButton.setText(date);
        timeButton.setText(formatTime(time));

        repeatGroup.setOnCheckedChangeListener(
                (group, checkedId) -> weekdays.setVisibility(
                        checkedId == R.id.repeatCustom
                                ? View.VISIBLE
                                : View.GONE
                )
        );

        if (recurring) {

            if (days.length() == 7) {

                repeatGroup.check(R.id.repeatDaily);

            } else {

                repeatGroup.check(R.id.repeatCustom);

                for (int i = 0; i < 7; i++) {

                    dayBoxes[i].setChecked(
                            days.contains(String.valueOf(i + 1))
                    );
                }
            }

            dateButton.setEnabled(false);

            view.findViewById(R.id.repeatOnce)
                    .setVisibility(View.GONE);

        } else {

            repeatGroup.check(R.id.repeatOnce);

            if (id != 0) {
                repeatGroup.setVisibility(View.GONE);
                weekdays.setVisibility(View.GONE);
            }
        }

        // Select date
        dateButton.setOnClickListener(v -> {

            Calendar calendar = Calendar.getInstance();

            DatePickerDialog picker = new DatePickerDialog(
                    this,
                    (datePicker, year, month, day) -> {

                        selectedDate[0] = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                year, month + 1, day
                        );

                        dateButton.setText(selectedDate[0]);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            picker.getDatePicker().setMinDate(
                    calendar.getTimeInMillis()
            );

            picker.show();
        });

        // Select time
        timeButton.setOnClickListener(v -> {

            Calendar calendar = Calendar.getInstance();

            new TimePickerDialog(
                    this,
                    (picker, hour, minute) -> {

                        selectedTime[0] = String.format(
                                Locale.US,
                                "%02d:%02d:00",
                                hour, minute
                        );

                        timeButton.setText(
                                formatTime(selectedTime[0])
                        );
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    false
            ).show();
        });

        clearTime.setOnClickListener(v -> {

            selectedTime[0] = "";
            timeButton.setText("Any time");
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(id == 0 ? "Add task" : "Edit task")
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String taskName =
                            nameInput.getText().toString().trim();

                    String taskDuration =
                            durationInput.getText().toString().trim();

                    if (taskName.isEmpty()) {

                        nameInput.setError("Enter task name");
                        return;
                    }

                    int repeat = repeatGroup
                            .getCheckedRadioButtonId();

                    String repeatDays = "";

                    if (repeat == R.id.repeatDaily) {

                        repeatDays = "1234567";

                    } else if (repeat == R.id.repeatCustom) {

                        StringBuilder builder =
                                new StringBuilder();

                        for (int i = 0; i < 7; i++) {

                            if (dayBoxes[i].isChecked()) {
                                builder.append(i + 1);
                            }
                        }

                        repeatDays = builder.toString();

                        if (repeatDays.isEmpty()) {

                            toast("Select at least one weekday");
                            return;
                        }
                    }

                    boolean saveRecurring =
                            recurring ||
                                    (id == 0 &&
                                            repeat != R.id.repeatOnce);

                    if (saveRecurring &&
                            routineNameExists(taskName, id)) {

                        toast("A routine with this name already exists");
                        return;
                    }

                    if (!recurring &&
                            selectedDate[0].compareTo(
                                    databaseHelper.getTodayDate()
                            ) < 0) {

                        toast("Please select a valid date");
                        return;
                    }

                    boolean saved;

                    if (id == 0) {

                        if (saveRecurring) {

                            saved = databaseHelper.addRoutine(
                                    taskName,
                                    taskDuration,
                                    selectedTime[0],
                                    selectedDate[0],
                                    repeatDays
                            ) != -1;

                        } else {

                            saved = databaseHelper.addTask(
                                    taskName,
                                    taskDuration,
                                    selectedTime[0],
                                    selectedDate[0]
                            );
                        }

                    } else if (recurring) {

                        saved = databaseHelper.editRoutine(
                                id,
                                taskName,
                                taskDuration,
                                selectedTime[0],
                                repeatDays
                        );

                    } else {

                        saved = databaseHelper.editUpcomingTask(
                                id,
                                taskName,
                                taskDuration,
                                selectedTime[0],
                                selectedDate[0]
                        );
                    }

                    if (saved) {

                        databaseHelper.generateTodayTasks();

                        dialog.dismiss();
                        loadData();

                        toast("Saved successfully");

                    } else {

                        toast("Unable to save. Check for duplicate tasks.");
                    }
                });
    }

    // Prevent duplicate active routine names
    private boolean routineNameExists(
            String name,
            int excludedId
    ) {

        Cursor cursor = databaseHelper.getRoutines();

        try {

            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                if (id != excludedId &&
                        read(cursor, "task_name")
                                .equalsIgnoreCase(name)) {

                    return true;
                }
            }

            return false;

        } finally {
            cursor.close();
        }
    }

    // Delete future task or stop recurring routine
    private void confirmDelete(
            int id,
            boolean recurring,
            String name
    ) {

        new AlertDialog.Builder(this)
                .setTitle(
                        recurring
                                ? "Stop routine?"
                                : "Delete task?"
                )
                .setMessage(
                        recurring
                                ? "Stop repeating " + name + "?"
                                : "Delete " + name + "?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        recurring ? "Stop" : "Delete",
                        (dialog, which) -> {

                            if (recurring) {

                                databaseHelper.stopRoutine(id);
                                toast("Routine stopped");

                            } else {

                                boolean deleted =
                                        databaseHelper.deleteUpcomingTask(id);

                                toast(deleted
                                        ? "Task deleted"
                                        : "Task could not be deleted");
                            }

                            loadData();
                        }
                )
                .show();
    }

    private void toast(String message) {

        Toast.makeText(
                this, message, Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (databaseHelper != null) {
            loadData();
        }
    }

    @Override
    protected void onDestroy() {

        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}
