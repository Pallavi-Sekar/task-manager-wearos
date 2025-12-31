package com.pallavi.assignment2.notification;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.presentation.NotificationTasksActivity;
import java.util.List;

/**
 * Foreground service for monitoring tasks and posting notifications on Wear OS.
 * This service ensures notifications are delivered even when the app is killed.
 * 
 * According to Wear OS documentation, foreground services are recommended
 * for continuous monitoring and event-triggered alerts.
 */
public class TaskNotificationService extends Service {
    
    private static final String TAG = "TaskNotificationService";
    private static final String CHANNEL_ID = "task_reminder_channel";
    private static final String CHANNEL_NAME = "Task Reminders";
    private static final String FOREGROUND_CHANNEL_ID = "task_service_channel";
    private static final int FOREGROUND_NOTIFICATION_ID = 1;
    
    private TaskRepository taskRepository;
    private NotificationManager notificationManager;
    
    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "TaskNotificationService created");
        
        taskRepository = new TaskRepository(this);
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        
        // Create notification channel
        createNotificationChannel();
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "TaskNotificationService started");
        
        // Check for tasks and post notifications first
        checkAndPostNotifications();
        
        // Stop the service immediately after checking
        // This prevents the foreground notification from staying visible
        // WorkManager will handle the periodic checks, we just use this for immediate execution
        stopSelf();
        
        // Return START_NOT_STICKY since we're stopping immediately
        return START_NOT_STICKY;
    }
    
    @Override
    public IBinder onBind(Intent intent) {
        return null; // This is not a bound service
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "TaskNotificationService destroyed");
    }
    
    /**
     * Creates the notification channel for Android O and above.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(getString(R.string.notification_channel_description));
            channel.setShowBadge(true);
            channel.enableVibration(true);
            notificationManager.createNotificationChannel(channel);
            
            // Create a separate channel with IMPORTANCE_NONE to hide the notification completely
            String foregroundChannelId = "task_service_channel";
            NotificationChannel foregroundChannel = new NotificationChannel(
                foregroundChannelId,
                "Task Service",
                NotificationManager.IMPORTANCE_NONE // IMPORTANCE_NONE hides the notification
            );
            foregroundChannel.setDescription("Background service for task monitoring");
            foregroundChannel.setShowBadge(false);
            foregroundChannel.enableVibration(false);
            foregroundChannel.setSound(null, null);
            // Disable all notification features
            foregroundChannel.enableLights(false);
            foregroundChannel.setShowBadge(false);
            notificationManager.createNotificationChannel(foregroundChannel);
        }
    }
    
    /**
     * Creates the foreground service notification.
     * This notification keeps the service running in the foreground.
     * Made completely invisible by using empty content and transparent icon.
     */
    private Notification createForegroundNotification() {
        // Use a separate low-priority channel for the foreground service notification
        String channelId = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
            FOREGROUND_CHANNEL_ID : CHANNEL_ID;
        
        // Create a completely invisible notification
        // Using IMPORTANCE_NONE channel should hide it completely
        Notification notification = new NotificationCompat.Builder(this, channelId)
            .setContentTitle(" ") // Single space (required, but minimal)
            .setContentText(" ") // Single space (required, but minimal)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history) // Required icon
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN) // Minimum priority
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setSilent(true) // No sound
            .setShowWhen(false) // Don't show timestamp
            .setVisibility(NotificationCompat.VISIBILITY_SECRET) // Hide from lock screen
            .setOnlyAlertOnce(true)
            .setLocalOnly(true) // Only show locally, not on other devices
            .build();
        
        return notification;
    }
    
    /**
     * Checks for tasks due within the next hour and posts notifications.
     */
    private void checkAndPostNotifications() {
        try {
            List<Task> tasksDueSoon = taskRepository.getTasksDueWithinNextHour();
            Log.d(TAG, "Found " + tasksDueSoon.size() + " tasks due within next hour");
            
            long currentTime = System.currentTimeMillis();
            
            for (Task task : tasksDueSoon) {
                // Only notify if task is due (not in the past)
                if (task.getDueDateMillis() >= currentTime) {
                    postNotificationForTask(task);
                } else {
                    Log.d(TAG, "Skipping task " + task.getTaskId() + " - already past due");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking tasks: " + e.getMessage(), e);
        }
    }
    
    /**
     * Posts a notification for a specific task with full-screen intent support.
     * This ensures the notification appears even when the app is off.
     * 
     * @param task Task to create notification for
     */
    private void postNotificationForTask(Task task) {
        try {
            long currentTime = System.currentTimeMillis();
            if (task.getDueDateMillis() < currentTime) {
                Log.d(TAG, "Skipping notification for task " + task.getTaskId() + " - already past due");
                return;
            }
            
            // Create intent for notification action (opens NotificationTasksActivity)
            Intent intent = new Intent(this, NotificationTasksActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            
            PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                Math.abs(task.getTaskId().hashCode()),
                intent,
                flags
            );
            
            // Create full-screen intent for Wear OS
            // This ensures the notification appears even when the app is off
            PendingIntent fullScreenIntent = PendingIntent.getActivity(
                this,
                Math.abs(task.getTaskId().hashCode()) + 1000,
                intent,
                flags
            );
            
            // Build notification with Task ID and Task Name
            String notificationText = getString(
                R.string.notification_content_text,
                task.getTaskName(),
                task.getTaskId()
            );
            
            NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(getString(R.string.notification_title_text))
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
                    this,
                    task.getTaskId()
                );
                
                int remindLaterFlags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    remindLaterFlags |= PendingIntent.FLAG_IMMUTABLE;
                }
                
                PendingIntent remindLaterPendingIntent = PendingIntent.getBroadcast(
                    this,
                    Math.abs(task.getTaskId().hashCode()) + 1,
                    remindLaterIntent,
                    remindLaterFlags
                );
                
                notificationBuilder.addAction(
                    android.R.drawable.ic_menu_recent_history,
                    getString(R.string.remind_me_later_button),
                    remindLaterPendingIntent
                );
            }
            
            Notification notification = notificationBuilder.build();
            
            // Post notification with unique ID based on task ID
            int notificationId = Math.abs(task.getTaskId().hashCode() % 1000);
            notificationManager.notify(notificationId, notification);
            Log.d(TAG, "Notification posted successfully for task: " + task.getTaskId());
        } catch (Exception e) {
            Log.e(TAG, "Error posting notification for task: " + task.getTaskId(), e);
        }
    }
}

