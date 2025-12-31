package com.pallavi.assignment2.data;

import java.io.Serializable;

/**
 * Data class representing a Task in the Task Manager application.
 * 
 * @param taskId Unique identifier for the task
 * @param taskName Short name/description of the task
 * @param dueDateMillis Due date and time in milliseconds (epoch time)
 * @param remindLaterCount Number of times "Remind Me Later" has been used (max 5)
 */
public class Task implements Serializable {
    private String taskId;
    private String taskName;
    private long dueDateMillis;
    private int remindLaterCount;
    
    /**
     * Constructor for Task.
     * 
     * @param taskId Unique identifier for the task
     * @param taskName Short name/description of the task
     * @param dueDateMillis Due date and time in milliseconds (epoch time)
     */
    public Task(String taskId, String taskName, long dueDateMillis) {
        this.taskId = taskId;
        this.taskName = taskName;
        this.dueDateMillis = dueDateMillis;
        this.remindLaterCount = 0;
    }
    
    /**
     * Constructor for Task with remindLaterCount.
     * 
     * @param taskId Unique identifier for the task
     * @param taskName Short name/description of the task
     * @param dueDateMillis Due date and time in milliseconds (epoch time)
     * @param remindLaterCount Number of times "Remind Me Later" has been used
     */
    public Task(String taskId, String taskName, long dueDateMillis, int remindLaterCount) {
        this.taskId = taskId;
        this.taskName = taskName;
        this.dueDateMillis = dueDateMillis;
        this.remindLaterCount = remindLaterCount;
    }
    
    /**
     * Creates a copy of this task with modified fields.
     * 
     * @param taskId New task ID (or null to keep current)
     * @param taskName New task name (or null to keep current)
     * @param dueDateMillis New due date (or -1 to keep current)
     * @param remindLaterCount New remind later count (or -1 to keep current)
     * @return New Task instance with modified fields
     */
    public Task copy(String taskId, String taskName, long dueDateMillis, int remindLaterCount) {
        return new Task(
            taskId != null ? taskId : this.taskId,
            taskName != null ? taskName : this.taskName,
            dueDateMillis != -1 ? dueDateMillis : this.dueDateMillis,
            remindLaterCount != -1 ? remindLaterCount : this.remindLaterCount
        );
    }
    
    /**
     * Checks if the task is due within the next hour from the current time.
     * 
     * @return true if task is due within next hour, false otherwise
     */
    public boolean isDueWithinNextHour() {
        long currentTime = System.currentTimeMillis();
        long oneHourInMillis = 60 * 60 * 1000L;
        long timeUntilDue = dueDateMillis - currentTime;
        return timeUntilDue > 0 && timeUntilDue <= oneHourInMillis;
    }
    
    /**
     * Checks if the task can still use "Remind Me Later" feature.
     * 
     * @return true if remindLaterCount is less than 5, false otherwise
     */
    public boolean canRemindLater() {
        return remindLaterCount < 5;
    }
    
    // Getters and Setters
    public String getTaskId() {
        return taskId;
    }
    
    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }
    
    public String getTaskName() {
        return taskName;
    }
    
    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }
    
    public long getDueDateMillis() {
        return dueDateMillis;
    }
    
    public void setDueDateMillis(long dueDateMillis) {
        this.dueDateMillis = dueDateMillis;
    }
    
    public int getRemindLaterCount() {
        return remindLaterCount;
    }
    
    public void setRemindLaterCount(int remindLaterCount) {
        this.remindLaterCount = remindLaterCount;
    }
}

