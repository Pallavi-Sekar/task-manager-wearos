package com.pallavi.assignment2.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.wear.widget.WearableLinearLayoutManager;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.databinding.ActivityListTasksBinding;
import com.pallavi.assignment2.presentation.adapter.TaskAdapter;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity for displaying a list of all tasks.
 * This activity shows all tasks in a WearableRecyclerView and allows users
 * to click on a task to edit it (bonus feature).
 */
public class ListTasksActivity extends AppCompatActivity implements TaskAdapter.OnTaskClickListener {
    
    private ActivityListTasksBinding binding;
    private TaskRepository taskRepository;
    private TaskAdapter taskAdapter;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize ViewBinding
        binding = ActivityListTasksBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Initialize TaskRepository
        taskRepository = new TaskRepository(this);
        
        // Set up RecyclerView
        setupRecyclerView();
        
        // Load tasks
        loadTasks();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Reload tasks when activity resumes (in case tasks were edited/deleted)
        loadTasks();
    }
    
    /**
     * Sets up the WearableRecyclerView with adapter and layout manager.
     */
    private void setupRecyclerView() {
        taskAdapter = new TaskAdapter(new ArrayList<>(), this);
        
        binding.recyclerViewTasks.setLayoutManager(new WearableLinearLayoutManager(this));
        binding.recyclerViewTasks.setAdapter(taskAdapter);
        binding.recyclerViewTasks.setEdgeItemsCenteringEnabled(true);
    }
    
    /**
     * Loads tasks from repository and updates the RecyclerView.
     */
    private void loadTasks() {
        List<Task> tasks = taskRepository.loadTasks();
        
        if (tasks.isEmpty()) {
            binding.recyclerViewTasks.setVisibility(View.GONE);
            binding.tvNoTasks.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerViewTasks.setVisibility(View.VISIBLE);
            binding.tvNoTasks.setVisibility(View.GONE);
            taskAdapter.updateTasks(tasks);
        }
    }
    
    /**
     * Handles task item click - navigates to Edit Task screen (bonus feature).
     * 
     * @param task The task that was clicked
     */
    @Override
    public void onTaskClick(Task task) {
        Intent intent = new Intent(this, EditTaskActivity.class);
        intent.putExtra("taskId", task.getTaskId());
        startActivity(intent);
    }
}

