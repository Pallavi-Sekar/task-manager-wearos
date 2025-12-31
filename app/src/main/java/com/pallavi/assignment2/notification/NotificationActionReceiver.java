package com.pallavi.assignment2.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import java.util.Calendar;

/**
 * BroadcastReceiver for handling notification action buttons.
 * Handles "Remind Me Later" action from notifications.
 */
public class NotificationActionReceiver extends BroadcastReceiver {
    
    private static final String TAG = "NotificationActionReceiver";
    private static final String ACTION_REMIND_LATER = "com.pallavi.assignment2.REMIND_LATER";
    private static final String EXTRA_TASK_ID = "taskId";
    private static final int REMIND_LATER_DELAY_MINUTES = 5;
    
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        
        if (ACTION_REMIND_LATER.equals(action)) {
            String taskId = intent.getStringExtra(EXTRA_TASK_ID);
            if (taskId != null) {
                handleRemindLater(context, taskId);
            }
        }
    }
    
    /**
     * Handles "Remind Me Later" action for a task.
     * Updates the task's due date to 5 minutes later and increments the remind count.
     * 
     * @param context Application context
     * @param taskId ID of the task to remind later
     */
    private void handleRemindLater(Context context, String taskId) {
        TaskRepository taskRepository = new TaskRepository(context);
        Task task = taskRepository.getTaskById(taskId);
        
        if (task == null) {
            Log.w(TAG, "Task not found: " + taskId);
            return;
        }
        
        if (!task.canRemindLater()) {
            Toast.makeText(
                context,
                context.getString(R.string.remind_me_later_limit_reached),
                Toast.LENGTH_SHORT
            ).show();
            return;
        }
        
        // Calculate new due date (5 minutes later)
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis());
        calendar.add(Calendar.MINUTE, REMIND_LATER_DELAY_MINUTES);
        long newDueDate = calendar.getTimeInMillis();
        
        // Update task with new due date and incremented remind count
        Task updatedTask = task.copy(
            null, // Keep task ID
            null, // Keep task name
            newDueDate,
            task.getRemindLaterCount() + 1
        );
        
        if (taskRepository.updateTask(updatedTask)) {
            // Cancel current notification
            android.app.NotificationManager notificationManager = 
                (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                notificationManager.cancel(Math.abs(taskId.hashCode() % 1000));
            }
            
            // Schedule notification for 5 minutes later
            TaskNotificationScheduler.scheduleOneTimeNotification(
                context,
                taskId,
                REMIND_LATER_DELAY_MINUTES
            );
            
            Log.d(TAG, "Remind later handled for task: " + taskId);
        } else {
            Log.e(TAG, "Failed to update task: " + taskId);
        }
    }
    
    /**
     * Creates an intent for the "Remind Me Later" action.
     * 
     * @param context Application context
     * @param taskId ID of the task
     * @return Intent for the action
     */
    public static Intent createRemindLaterIntent(Context context, String taskId) {
        Intent intent = new Intent(context, NotificationActionReceiver.class);
        intent.setAction(ACTION_REMIND_LATER);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        return intent;
    }
}

