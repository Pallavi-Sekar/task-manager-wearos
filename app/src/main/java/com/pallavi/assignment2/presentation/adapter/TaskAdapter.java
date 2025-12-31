package com.pallavi.assignment2.presentation.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.databinding.ItemTaskBinding;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying tasks in a list.
 * This adapter handles the display of task items in the WearableRecyclerView.
 * 
 * @param tasks List of tasks to display
 * @param onTaskClickListener Listener interface for handling task item clicks
 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {
    
    private List<Task> tasks;
    private OnTaskClickListener onTaskClickListener;
    
    /**
     * Interface for handling task item click events.
     */
    public interface OnTaskClickListener {
        /**
         * Called when a task item is clicked.
         * 
         * @param task The task that was clicked
         */
        void onTaskClick(Task task);
    }
    
    /**
     * Constructor for TaskAdapter.
     * 
     * @param tasks List of tasks to display
     * @param onTaskClickListener Listener for task clicks
     */
    public TaskAdapter(List<Task> tasks, OnTaskClickListener onTaskClickListener) {
        this.tasks = tasks;
        this.onTaskClickListener = onTaskClickListener;
    }
    
    /**
     * ViewHolder class for holding task item views.
     */
    public static class TaskViewHolder extends RecyclerView.ViewHolder {
        private ItemTaskBinding binding;
        
        /**
         * Constructor for TaskViewHolder.
         * 
         * @param binding ViewBinding for the task item layout
         */
        public TaskViewHolder(ItemTaskBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        
        /**
         * Binds task data to the view holder.
         * 
         * @param task Task to bind
         * @param listener Click listener for the task item
         */
        public void bind(Task task, OnTaskClickListener listener) {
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
            
            // Set click listener for edit button
            binding.btnEdit.setOnClickListener(v -> {
                // Prevent card click from triggering
                v.getParent().requestDisallowInterceptTouchEvent(true);
                listener.onTaskClick(task);
            });
            
            // Remove card click listener since we have edit button now
            binding.getRoot().setOnClickListener(null);
        }
    }
    
    @Override
    public TaskViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemTaskBinding binding = ItemTaskBinding.inflate(
            LayoutInflater.from(parent.getContext()),
            parent,
            false
        );
        return new TaskViewHolder(binding);
    }
    
    @Override
    public void onBindViewHolder(TaskViewHolder holder, int position) {
        holder.bind(tasks.get(position), onTaskClickListener);
    }
    
    @Override
    public int getItemCount() {
        return tasks.size();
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

