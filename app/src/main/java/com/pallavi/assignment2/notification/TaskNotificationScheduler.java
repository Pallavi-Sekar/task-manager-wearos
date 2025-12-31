package com.pallavi.assignment2.notification;

import android.content.Context;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;

/**
 * Utility class for scheduling periodic task notification checks.
 * This class manages the WorkManager periodic work that checks for tasks
 * due within the next hour and posts notifications.
 */
public class TaskNotificationScheduler {
    
    private static final String WORK_NAME = "task_notification_work";
    
    /**
     * Schedules a periodic check for tasks due within the next hour.
     * The work runs every 1 hour.
     * 
     * IMPORTANT: This work will run even when the app is not running.
     * WorkManager handles background execution automatically and persists
     * the work across device reboots and app restarts.
     * 
     * Uses OneTimeWorkRequest with chaining to achieve 1-hour intervals.
     * 
     * @param context Application context
     */
    public static void schedulePeriodicCheck(Context context) {
        // Cancel any existing work
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_NAME);
        
        // Define constraints (device can be charging, on any network, etc.)
        // NOT_REQUIRED means work can run without network, ensuring it works offline
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build();
        
        // Use OneTimeWorkRequest with 1-hour delay
        // The worker will reschedule itself to create a recurring pattern
        OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(TaskNotificationWorker.class)
            .setConstraints(constraints)
            .setInitialDelay(1, TimeUnit.HOURS)
            .addTag(WORK_NAME)
            .build();
        
        // Enqueue the work
        WorkManager.getInstance(context).enqueue(workRequest);
    }
    
    /**
     * Schedules the next periodic check. Called by the worker after completion.
     * This creates a recurring pattern with 1-hour intervals.
     * 
     * @param context Application context
     */
    public static void scheduleNextCheck(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build();
        
        OneTimeWorkRequest nextWork = new OneTimeWorkRequest.Builder(TaskNotificationWorker.class)
            .setConstraints(constraints)
            .setInitialDelay(1, TimeUnit.HOURS)
            .addTag(WORK_NAME)
            .build();
        
        WorkManager.getInstance(context).enqueue(nextWork);
    }
    
    /**
     * Triggers an immediate check for tasks due within the next hour.
     * This is useful when tasks are added or updated.
     * 
     * @param context Application context
     */
    public static void triggerImmediateCheck(Context context) {
        // Define constraints
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build();
        
        // Create one-time work request for immediate execution
        OneTimeWorkRequest immediateWork = new OneTimeWorkRequest.Builder(
            TaskNotificationWorker.class
        )
            .setConstraints(constraints)
            .build();
        
        // Enqueue the work immediately
        WorkManager.getInstance(context).enqueue(immediateWork);
    }
    
    /**
     * Cancels the periodic notification check.
     * 
     * @param context Application context
     */
    public static void cancelPeriodicCheck(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }
    
    /**
     * Schedules a one-time notification for a specific task after a delay.
     * This is used for the "Remind Me Later" feature.
     * 
     * @param context Application context
     * @param taskId ID of the task to notify about
     * @param delayMinutes Delay in minutes before showing the notification
     */
    public static void scheduleOneTimeNotification(Context context, String taskId, int delayMinutes) {
        // Define constraints
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build();
        
        // Create data bundle with task ID
        Data inputData = new Data.Builder()
            .putString("taskId", taskId)
            .putBoolean("isOneTime", true)
            .build();
        
        // Create one-time work request with unique name based on task ID
        // This allows us to cancel it later if the task is deleted
        String workName = "one_time_notification_" + taskId;
        OneTimeWorkRequest oneTimeWork = new OneTimeWorkRequest.Builder(
            TaskNotificationWorker.class
        )
            .setConstraints(constraints)
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(inputData)
            .addTag("task_" + taskId) // Add tag for easy cancellation
            .build();
        
        // Enqueue the work
        WorkManager.getInstance(context).enqueue(oneTimeWork);
    }
    
    /**
     * Cancels all pending notifications for a specific task.
     * This should be called when a task is deleted.
     * 
     * @param context Application context
     * @param taskId ID of the task to cancel notifications for
     */
    public static void cancelTaskNotifications(Context context, String taskId) {
        // Cancel all work with the task tag
        WorkManager.getInstance(context).cancelAllWorkByTag("task_" + taskId);
        
        // Also cancel any one-time work requests for this task
        // Note: We can't directly cancel by name for OneTimeWorkRequest,
        // but the tag-based cancellation above should handle it
    }
}

