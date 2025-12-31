package com.pallavi.assignment2.presentation;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.wear.widget.WearableLinearLayoutManager;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.databinding.ActivityNotificationTasksBinding;
import com.pallavi.assignment2.presentation.adapter.NotificationTaskAdapter;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity that displays tasks due within the next hour.
 * This activity is launched when the user taps on a notification.
 * It shows all tasks that are due within the next hour from the current time.
 * Includes "Remind Me Later" functionality (bonus feature).
 */
public class NotificationTasksActivity extends AppCompatActivity {
    
    private ActivityNotificationTasksBinding binding;
    private TaskRepository taskRepository;
    private NotificationTaskAdapter taskAdapter;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize ViewBinding
        binding = ActivityNotificationTasksBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Initialize TaskRepository
        taskRepository = new TaskRepository(this);
        
        // Set up RecyclerView
        setupRecyclerView();
        
        // Load tasks due within next hour
        loadTasksDueWithinNextHour();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Reload tasks when activity resumes
        loadTasksDueWithinNextHour();
    }
    
    /**
     * Sets up the WearableRecyclerView with adapter and layout manager.
     */
    private void setupRecyclerView() {
        taskAdapter = new NotificationTaskAdapter(new ArrayList<>(), this);
        
        // Set action listener to refresh list when tasks are deleted
        taskAdapter.setActionListener(() -> loadTasksDueWithinNextHour());
        
        binding.recyclerViewTasks.setLayoutManager(new WearableLinearLayoutManager(this));
        binding.recyclerViewTasks.setAdapter(taskAdapter);
        binding.recyclerViewTasks.setEdgeItemsCenteringEnabled(true);
    }
    
    /**
     * Loads tasks due within the next hour and updates the RecyclerView.
     */
    private void loadTasksDueWithinNextHour() {
        List<com.pallavi.assignment2.data.Task> tasks = taskRepository.getTasksDueWithinNextHour();
        
        if (tasks.isEmpty()) {
            binding.recyclerViewTasks.setVisibility(View.GONE);
            binding.tvNoTasks.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerViewTasks.setVisibility(View.VISIBLE);
            binding.tvNoTasks.setVisibility(View.GONE);
            taskAdapter.updateTasks(tasks);
        }
    }
}

