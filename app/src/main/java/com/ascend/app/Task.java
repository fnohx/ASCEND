
package com.ascend.app;

public class Task {

    private int id;
    private String name;
    private String duration;
    private boolean completed;

    // Constructor
    public Task(int id, String name,
                String duration, boolean completed) {

        this.id = id;
        this.name = name;
        this.duration = duration;
        this.completed = completed;
    }

    // Get task ID
    public int getId() {
        return id;
    }

    // Get task name
    public String getName() {
        return name;
    }

    // Get task duration
    public String getDuration() {
        return duration;
    }

    // Get completion status
    public boolean isCompleted() {
        return completed;
    }

    // Change task name
    public void setName(String name) {
        this.name = name;
    }

    // Change task duration
    public void setDuration(String duration) {
        this.duration = duration;
    }

    // Change completion status
    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
