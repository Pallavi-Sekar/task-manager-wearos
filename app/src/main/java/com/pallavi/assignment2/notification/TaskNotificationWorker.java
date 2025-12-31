package com.pallavi.assignment2.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.presentation.NotificationTasksActivity;
import java.util.List;

/**
 * Worker class that periodically checks for tasks due within the next hour
 * and posts notifications for them.
 * 
 * IMPORTANT: This worker runs in the background even when the app is not running.
 * WorkManager automatically handles:
 * - Background execution when app is closed
 * - Persistence across device reboots
 * - Retry logic for failed work
 * - Battery optimization compliance
 * 
 * The worker uses SharedPreferences to read task data, which persists
 * even when the app is not running, ensuring notifications work offline.
 */
public class TaskNotificationWorker extends Worker {
    
    private TaskRepository taskRepository;
    private NotificationManager notificationManager;
    
    private static final String CHANNEL_ID = "task_reminder_channel";
    private static final String CHANNEL_NAME = "Task Reminders";
    private static final int NOTIFICATION_ID_BASE = 1000;
    private static final String TAG = "TaskNotificationWorker";
    
    /**
     * Constructor for TaskNotificationWorker.
     * 
     * @param context Application context
     * @param params Worker parameters
     */
    public TaskNotificationWorker(Context context, WorkerParameters params) {
        super(context, params);
        this.taskRepository = new TaskRepository(context);
        this.notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }
    
    @Override
    public Result doWork() {
        try {
            Log.d(TAG, "TaskNotificationWorker started");
            
            // Create notification channel if needed
            createNotificationChannel();
            
            // Note: WorkManager handles background execution automatically
            // No need for persistent foreground service - WorkManager persists across app kills
            
            // Check if this is a one-time notification request
            String taskId = getInputData().getString("taskId");
            boolean isOneTime = getInputData().getBoolean("isOneTime", false);
            
            if (isOneTime && taskId != null) {
                // Handle one-time notification for specific task
                Log.d(TAG, "Processing one-time notification for task: " + taskId);
                Task task = taskRepository.getTaskById(taskId);
                if (task != null) {
                    postNotificationForTask(task, Math.abs(task.getTaskId().hashCode() % 1000));
                    Log.d(TAG, "Notification posted for task: " + taskId);
                } else {
                    Log.w(TAG, "Task not found: " + taskId);
                }
            } else {
                // Periodic check - get tasks due within next hour
                Log.d(TAG, "Processing periodic check for tasks due within next hour");
                List<Task> tasksDueSoon = taskRepository.getTasksDueWithinNextHour();
                Log.d(TAG, "Found " + tasksDueSoon.size() + " tasks due within next hour");
                
                // Post notification for each task that is actually due
                // Use task ID hash for consistent notification IDs
                for (Task task : tasksDueSoon) {
                    // Only notify if task is due (not in the past)
                    long currentTime = System.currentTimeMillis();
                    if (task.getDueDateMillis() >= currentTime) {
                        int notificationId = Math.abs(task.getTaskId().hashCode() % 1000);
                        postNotificationForTask(task, notificationId);
                        Log.d(TAG, "Notification posted for task: " + task.getTaskId() + " - " + task.getTaskName());
                    } else {
                        Log.d(TAG, "Skipping task " + task.getTaskId() + " - already past due");
                    }
                }
                
                if (tasksDueSoon.isEmpty()) {
                    Log.d(TAG, "No tasks due within next hour");
                }
            }
            
            // Reschedule the next check (1 hour interval)
            // This creates a recurring pattern that bypasses the 15-minute minimum for PeriodicWorkRequest
            if (!isOneTime) {
                TaskNotificationScheduler.scheduleNextCheck(getApplicationContext());
            }
            
            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "Error in TaskNotificationWorker: " + e.getMessage(), e);
            return Result.retry();
        }
    }
    
    
    
    /**
     * Creates a notification channel for Android O and above.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getApplicationContext().getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(getApplicationContext().getString(R.string.notification_channel_description));
            notificationManager.createNotificationChannel(channel);
        }
    }
    
    /**
     * Posts a notification for a specific task.
     * Only posts notification if the task is actually due (not in the past).
     * 
     * @param task Task to create notification for
     * @param notificationId Unique notification ID
     */
    private void postNotificationForTask(Task task, int notificationId) {
        try {
            // Only show notification if task is actually due (not in the past)
            long currentTime = System.currentTimeMillis();
            if (task.getDueDateMillis() < currentTime) {
                Log.d(TAG, "Skipping notification for task " + task.getTaskId() + " - already past due");
                return;
            }
            
            // Create intent for notification action (opens NotificationTasksActivity)
            Intent intent = new Intent(getApplicationContext(), NotificationTasksActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            
            PendingIntent pendingIntent = PendingIntent.getActivity(
                getApplicationContext(),
                Math.abs(task.getTaskId().hashCode()),
                intent,
                flags
            );
            
            // Build notification with Task ID and Task Name
            String notificationText = getApplicationContext().getString(
                R.string.notification_content_text,
                task.getTaskName(),
                task.getTaskId()
            );
            
            // Create full-screen intent for Wear OS
            // This ensures the notification appears even when the app is off
            PendingIntent fullScreenIntent = PendingIntent.getActivity(
                getApplicationContext(),
                Math.abs(task.getTaskId().hashCode()) + 1000,
                intent,
                flags
            );
            
            NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(getApplicationContext(), CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(getApplicationContext().getString(R.string.notification_title_text))
                .setContentText(notificationText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(notificationText))
                .setContentIntent(pendingIntent)
                .setFullScreenIntent(fullScreenIntent, true) // Full-screen intent for Wear OS
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_MAX) // Maximum priority for Wear OS
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_ALL) // Sound, vibration, lights
                .setVibrate(new long[]{0, 250, 250, 250}); // Vibration pattern
            
            // Add "Remind Me Later" action button if task can still be reminded
            if (task.canRemindLater()) {
                Intent remindLaterIntent = NotificationActionReceiver.createRemindLaterIntent(
                    getApplicationContext(),
                    task.getTaskId()
                );
                
                int remindLaterFlags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    remindLaterFlags |= PendingIntent.FLAG_IMMUTABLE;
                }
                
                PendingIntent remindLaterPendingIntent = PendingIntent.getBroadcast(
                    getApplicationContext(),
                    Math.abs(task.getTaskId().hashCode()) + 1, // Different request code
                    remindLaterIntent,
                    remindLaterFlags
                );
                
                notificationBuilder.addAction(
                    android.R.drawable.ic_menu_recent_history,
                    getApplicationContext().getString(R.string.remind_me_later_button),
                    remindLaterPendingIntent
                );
            }
            
            android.app.Notification notification = notificationBuilder.build();
            
            // Post notification with unique ID
            notificationManager.notify(notificationId, notification);
            Log.d(TAG, "Notification posted successfully for task: " + task.getTaskId());
        } catch (Exception e) {
            Log.e(TAG, "Error posting notification for task: " + task.getTaskId(), e);
        }
    }
}

