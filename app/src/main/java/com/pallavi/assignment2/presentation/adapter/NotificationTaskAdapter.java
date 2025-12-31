package com.pallavi.assignment2.presentation.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.databinding.ItemNotificationTaskBinding;
import com.pallavi.assignment2.notification.TaskNotificationScheduler;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying tasks in the notification screen.
 * This adapter includes a "Remind Me Later" button for each task (bonus feature).
 * 
 * @param tasks List of tasks to display
 * @param context Context for accessing resources and services
 */
public class NotificationTaskAdapter extends RecyclerView.Adapter<NotificationTaskAdapter.NotificationTaskViewHolder> {
    
    private List<Task> tasks;
    private Context context;
    private TaskRepository taskRepository;
    private OnTaskActionListener actionListener;
    private static final int REMIND_LATER_DELAY_MINUTES = 5;
    private static final int MAX_REMIND_LATER_COUNT = 5;
    
    /**
     * Interface for handling task actions (remind later, delete).
     */
    public interface OnTaskActionListener {
        void onTaskDeleted();
    }
    
    /**
     * Constructor for NotificationTaskAdapter.
     * 
     * @param tasks List of tasks to display
     * @param context Context for accessing resources
     */
    public NotificationTaskAdapter(List<Task> tasks, Context context) {
        this.tasks = tasks;
        this.context = context;
        this.taskRepository = new TaskRepository(context);
    }
    
    /**
     * Sets the action listener for task actions.
     * 
     * @param listener Action listener
     */
    public void setActionListener(OnTaskActionListener listener) {
        this.actionListener = listener;
    }
    
    /**
     * ViewHolder class for holding notification task item views.
     */
    public static class NotificationTaskViewHolder extends RecyclerView.ViewHolder {
        private ItemNotificationTaskBinding binding;
        
        /**
         * Constructor for NotificationTaskViewHolder.
         * 
         * @param binding ViewBinding for the notification task item layout
         */
        public NotificationTaskViewHolder(ItemNotificationTaskBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        
        /**
         * Binds task data to the view holder.
         * 
         * @param task Task to bind
         * @param onRemindLaterClick Callback for "Remind Me Later" button click
         * @param onDeleteClick Callback for "Delete" button click
         */
        public void bind(Task task, OnRemindLaterClickListener onRemindLaterClick, OnDeleteClickListener onDeleteClick) {
            binding.tvTaskName.setText(task.getTaskName());
            
            // Format due date and time
            SimpleDateFormat dateFormat = new SimpleDateFormat(
                binding.getRoot().getContext().getString(R.string.date_time_format),
                Locale.getDefault()
            );
            String dueDateTime = dateFormat.format(new Date(task.getDueDateMillis()));
            binding.tvDueDateTime.setText(
                binding.getRoot().getContext().getString(
                    R.string.due_date_time_prefix,
                    dueDateTime
                )
            );
            
            // Display task ID
            binding.tvTaskId.setText(
                binding.getRoot().getContext().getString(
                    R.string.task_id_prefix,
                    task.getTaskId()
                )
            );
            
            // Handle "Remind Me Later" button
            if (task.canRemindLater()) {
                binding.btnRemindLater.setVisibility(View.VISIBLE);
                binding.btnRemindLater.setOnClickListener(v -> onRemindLaterClick.onRemindLaterClick(task));
            } else {
                binding.btnRemindLater.setVisibility(View.GONE);
            }
            
            // Handle "Delete" button - always visible
            binding.btnDelete.setVisibility(View.VISIBLE);
            binding.btnDelete.setOnClickListener(v -> onDeleteClick.onDeleteClick(task));
        }
    }
    
    /**
     * Interface for handling "Remind Me Later" button clicks.
     */
    public interface OnRemindLaterClickListener {
        void onRemindLaterClick(Task task);
    }
    
    /**
     * Interface for handling "Delete" button clicks.
     */
    public interface OnDeleteClickListener {
        void onDeleteClick(Task task);
    }
    
    @Override
    public NotificationTaskViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemNotificationTaskBinding binding = ItemNotificationTaskBinding.inflate(
            LayoutInflater.from(parent.getContext()),
            parent,
            false
        );
        return new NotificationTaskViewHolder(binding);
    }
    
    @Override
    public void onBindViewHolder(NotificationTaskViewHolder holder, int position) {
        holder.bind(tasks.get(position), this::handleRemindLater, this::handleDelete);
    }
    
    @Override
    public int getItemCount() {
        return tasks.size();
    }
    
    /**
     * Handles "Remind Me Later" action for a task.
     * Updates the task's due date to 5 minutes later, increments the remind count,
     * and schedules a notification for 5 minutes later.
     * 
     * @param task Task to remind later
     */
    private void handleRemindLater(Task task) {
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
            // Schedule notification for 5 minutes later
            TaskNotificationScheduler.scheduleOneTimeNotification(
                context,
                task.getTaskId(),
                REMIND_LATER_DELAY_MINUTES
            );
            
            Toast.makeText(
                context,
                context.getString(R.string.remind_later_success, REMIND_LATER_DELAY_MINUTES),
                Toast.LENGTH_SHORT
            ).show();
            
            // Remove task from list if it's no longer due within next hour
            // (since we moved it 5 minutes later, it might still be due, but let's refresh)
            if (actionListener != null) {
                actionListener.onTaskDeleted(); // Refresh the list
            } else {
                // Fallback: refresh the list manually
                List<Task> updatedTasks = new ArrayList<>();
                for (Task t : tasks) {
                    if (t.getTaskId().equals(task.getTaskId())) {
                        // Only keep if still due within next hour
                        if (updatedTask.isDueWithinNextHour()) {
                            updatedTasks.add(updatedTask);
                        }
                    } else {
                        updatedTasks.add(t);
                    }
                }
                updateTasks(updatedTasks);
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.remind_later_failed),
                Toast.LENGTH_SHORT
            ).show();
        }
    }
    
    /**
     * Handles "Delete" action for a task.
     * Deletes the task from the repository.
     * 
     * @param task Task to delete
     */
    private void handleDelete(Task task) {
        String taskId = task.getTaskId();
        if (taskRepository.deleteTask(taskId)) {
            // Cancel any pending notifications for this task
            TaskNotificationScheduler.cancelTaskNotifications(context, taskId);
            
            // Cancel any active notifications for this task
            android.app.NotificationManager notificationManager = 
                (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                // Cancel notification using task ID hash
                notificationManager.cancel(Math.abs(taskId.hashCode() % 1000));
            }
            
            Toast.makeText(
                context,
                context.getString(R.string.task_deleted_successfully),
                Toast.LENGTH_SHORT
            ).show();
            
            // Remove task from list and notify adapter
            List<Task> updatedTasks = new ArrayList<>();
            for (Task t : tasks) {
                if (!t.getTaskId().equals(taskId)) {
                    updatedTasks.add(t);
                }
            }
            updateTasks(updatedTasks);
            
            // Notify listener to refresh the activity
            if (actionListener != null) {
                actionListener.onTaskDeleted();
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.error_task_delete_failed),
                Toast.LENGTH_SHORT
            ).show();
        }
    }
    
    /**
     * Updates the list of tasks and notifies the adapter.
     * 
     * @param newTasks New list of tasks to display
     */
    public void updateTasks(List<Task> newTasks) {
        this.tasks = newTasks;
        notifyDataSetChanged();
    }
}

