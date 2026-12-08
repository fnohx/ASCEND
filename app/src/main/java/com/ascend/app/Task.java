
package com.ascend.app;

public class Task {

    private int id;
    private String name;
    private String duration;
    private boolean completed;

    // Scheduling information
    private String scheduledTime;
    private int routineId;

    // Constructor for existing dashboard
    public Task(int id, String name,
                String duration, boolean completed) {

        this(id, name, duration, completed, "", 0);
    }

    // Constructor for scheduled tasks
    public Task(int id, String name,
                String duration, boolean completed,
                String scheduledTime, int routineId) {

        this.id = id;
        this.name = name;
        this.duration = duration;
        this.completed = completed;
        this.scheduledTime = scheduledTime;
        this.routineId = routineId;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDuration() {
        return duration;
    }

    public boolean isCompleted() {
        return completed;
    }

    public String getScheduledTime() {
        return scheduledTime;
    }

    public int getRoutineId() {
        return routineId;
    }

    // Check whether task is recurring
    public boolean isRecurring() {
        return routineId > 0;
    }

    // Setters
    public void setName(String name) {
        this.name = name;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public void setScheduledTime(String scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

    public void setRoutineId(int routineId) {
        this.routineId = routineId;
    }
}
