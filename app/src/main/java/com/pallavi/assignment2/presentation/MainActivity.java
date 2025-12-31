package com.pallavi.assignment2.presentation;

import android.content.Intent;
import android.os.Bundle;
import androidx.activity.ComponentActivity;
import androidx.core.splashscreen.SplashScreen;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.databinding.ActivityMainBinding;
import com.pallavi.assignment2.notification.TaskNotificationScheduler;

/**
 * Main Activity - Home Screen of the Task Manager application.
 * This activity provides options to either add a new task or view the list of existing tasks.
 * It also initializes the notification scheduler when the app starts.
 */
public class MainActivity extends ComponentActivity {
    
    private ActivityMainBinding binding;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Install splash screen
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        
        super.onCreate(savedInstanceState);
        
        // Set theme
        setTheme(R.style.Theme_TaskManager);
        
        // Initialize ViewBinding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Start notification scheduler
        TaskNotificationScheduler.schedulePeriodicCheck(this);
        
        // Set up click listeners
        setupClickListeners();
    }
    
    /**
     * Sets up click listeners for the buttons on the home screen.
     */
    private void setupClickListeners() {
        // Navigate to Add Task screen when Add Task button is clicked
        binding.btnAddTask.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddTaskActivity.class);
            startActivity(intent);
        });
        
        // Navigate to List Tasks screen when List Tasks button is clicked
        binding.btnListTasks.setOnClickListener(v -> {
            Intent intent = new Intent(this, ListTasksActivity.class);
            startActivity(intent);
        });
    }
}

