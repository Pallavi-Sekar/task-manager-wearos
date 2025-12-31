package com.pallavi.assignment2.presentation;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.databinding.ActivityEditTaskBinding;
import com.pallavi.assignment2.notification.TaskNotificationScheduler;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/**
 * Activity for editing an existing task (Bonus Feature).
 * This activity allows users to:
 * - Edit task name and due date/time
 * - Delete the task
 * - Use "Remind Me Later" feature (up to 5 times)
 */
public class EditTaskActivity extends AppCompatActivity {
    
    private ActivityEditTaskBinding binding;
    private TaskRepository taskRepository;
    private Task currentTask;
    private Calendar selectedCalendar;
    
    private static final int REMIND_LATER_DELAY_MINUTES = 5;
    private static final int MAX_REMIND_LATER_COUNT = 5;
    private static final String TAG = "EditTaskActivity";
    
    // Activity Result Launcher for voice input
    private ActivityResultLauncher<Intent> voiceInputLauncher;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize ViewBinding
        binding = ActivityEditTaskBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Initialize TaskRepository
        taskRepository = new TaskRepository(this);
        
        // Get task ID from intent
        String taskId = getIntent().getStringExtra("taskId");
        if (taskId == null) {
            Toast.makeText(this, getString(R.string.error_task_not_found), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        // Load task
        currentTask = taskRepository.getTaskById(taskId);
        if (currentTask == null) {
            Toast.makeText(this, getString(R.string.error_task_not_found), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        // Initialize calendar
        selectedCalendar = Calendar.getInstance();
        
        // Initialize voice input launcher
        initializeVoiceInputLauncher();
        
        // Populate UI with task data
        populateTaskData();
        
        // Set up click listeners
        setupClickListeners();
        
        // Update remind later button visibility
        updateRemindLaterButton();
    }
    
    /**
     * Initializes the Activity Result Launcher for voice input.
     */
    private void initializeVoiceInputLauncher() {
        voiceInputLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                @Override
                public void onActivityResult(ActivityResult result) {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        ArrayList<String> results = result.getData().getStringArrayListExtra(
                            RecognizerIntent.EXTRA_RESULTS
                        );
                        if (results != null && !results.isEmpty()) {
                            String recognizedText = results.get(0);
                            binding.tilTaskName.getEditText().setText(recognizedText);
                            Toast.makeText(
                                EditTaskActivity.this,
                                "Voice input received: " + recognizedText,
                                Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            Toast.makeText(
                                EditTaskActivity.this,
                                "No speech recognized",
                                Toast.LENGTH_SHORT
                            ).show();
                        }
                    } else if (result.getResultCode() == Activity.RESULT_CANCELED) {
                        Toast.makeText(
                            EditTaskActivity.this,
                            "Voice input cancelled",
                            Toast.LENGTH_SHORT
                        ).show();
                    }
                }
            }
        );
    }
    
    /**
     * Populates the UI with the current task's data.
     */
    private void populateTaskData() {
        binding.tvTaskId.setText(currentTask.getTaskId());
        binding.tilTaskName.getEditText().setText(currentTask.getTaskName());
        
        // Set date and time
        selectedCalendar.setTimeInMillis(currentTask.getDueDateMillis());
        
        SimpleDateFormat dateFormat = new SimpleDateFormat(
            getString(R.string.date_format),
            Locale.getDefault()
        );
        binding.tvDueDate.setText(dateFormat.format(selectedCalendar.getTime()));
        
        SimpleDateFormat timeFormat = new SimpleDateFormat(
            getString(R.string.time_format),
            Locale.getDefault()
        );
        binding.tvDueTime.setText(timeFormat.format(selectedCalendar.getTime()));
        
        // Update remind count display
        updateRemindCountDisplay();
    }
    
    /**
     * Updates the remind later button visibility and remind count display.
     */
    private void updateRemindLaterButton() {
        if (currentTask.canRemindLater()) {
            binding.btnRemindLater.setVisibility(View.VISIBLE);
            binding.tvRemindCount.setVisibility(View.VISIBLE);
        } else {
            binding.btnRemindLater.setVisibility(View.GONE);
            binding.tvRemindCount.setVisibility(View.VISIBLE);
        }
    }
    
    /**
     * Updates the remind count display text.
     */
    private void updateRemindCountDisplay() {
        int remindCount = currentTask.getRemindLaterCount();
        if (remindCount > 0) {
            String countText = getString(R.string.remind_count_used, remindCount, MAX_REMIND_LATER_COUNT);
            binding.tvRemindCount.setText(countText);
        } else {
            binding.tvRemindCount.setText(getString(R.string.remind_count_available, MAX_REMIND_LATER_COUNT));
        }
    }
    
    /**
     * Sets up click listeners for all interactive elements.
     */
    private void setupClickListeners() {
        // Voice input button
        binding.btnVoiceInput.setOnClickListener(v -> startVoiceInput());
        
        // Date picker button
        binding.btnSelectDate.setOnClickListener(v -> showDatePicker());
        
        // Time picker button
        binding.btnSelectTime.setOnClickListener(v -> showTimePicker());
        
        // Update task button
        binding.btnUpdateTask.setOnClickListener(v -> updateTask());
        
        // Delete task button
        binding.btnDeleteTask.setOnClickListener(v -> deleteTask());
        
        // Remind me later button
        binding.btnRemindLater.setOnClickListener(v -> remindLater());
    }
    
    /**
     * Checks if voice input is available on this device.
     * @return true if speech recognition is available, false otherwise
     */
    private boolean isVoiceInputAvailable() {
        // Check if the intent can be resolved (more reliable than SpeechRecognizer check)
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        PackageManager pm = getPackageManager();
        
        // Check if any activity can handle this intent
        return pm.queryIntentActivities(intent, 0).size() > 0;
    }
    
    /**
     * Starts voice input for task name.
     */
    private void startVoiceInput() {
        // Check if voice input is available
        if (!isVoiceInputAvailable()) {
            Toast.makeText(
                this,
                getString(R.string.error_voice_input_unavailable),
                Toast.LENGTH_SHORT
            ).show();
            Log.e(TAG, "Voice input not available on this device");
            return;
        }
        
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.task_name_hint));
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString());
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            
            // Launch voice input using Activity Result Launcher
            voiceInputLauncher.launch(intent);
            Log.d(TAG, "Voice input intent launched");
        } catch (Exception e) {
            Log.e(TAG, "Error launching voice input: " + e.getMessage(), e);
            Toast.makeText(
                this,
                getString(R.string.error_voice_input_failed) + ": " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }
    
    /**
     * Shows date picker dialog.
     */
    private void showDatePicker() {
        int year = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(
            this,
            (view, selectedYear, selectedMonth, selectedDay) -> {
                selectedCalendar.set(Calendar.YEAR, selectedYear);
                selectedCalendar.set(Calendar.MONTH, selectedMonth);
                selectedCalendar.set(Calendar.DAY_OF_MONTH, selectedDay);
                
                SimpleDateFormat dateFormat = new SimpleDateFormat(
                    getString(R.string.date_format),
                    Locale.getDefault()
                );
                binding.tvDueDate.setText(dateFormat.format(selectedCalendar.getTime()));
            },
            year,
            month,
            day
        );
        
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        datePickerDialog.show();
    }
    
    /**
     * Shows time picker dialog.
     */
    private void showTimePicker() {
        int hour = selectedCalendar.get(Calendar.HOUR_OF_DAY);
        int minute = selectedCalendar.get(Calendar.MINUTE);
        
        TimePickerDialog timePickerDialog = new TimePickerDialog(
            this,
            (view, selectedHour, selectedMinute) -> {
                selectedCalendar.set(Calendar.HOUR_OF_DAY, selectedHour);
                selectedCalendar.set(Calendar.MINUTE, selectedMinute);
                selectedCalendar.set(Calendar.SECOND, 0);
                selectedCalendar.set(Calendar.MILLISECOND, 0);
                
                SimpleDateFormat timeFormat = new SimpleDateFormat(
                    getString(R.string.time_format),
                    Locale.getDefault()
                );
                binding.tvDueTime.setText(timeFormat.format(selectedCalendar.getTime()));
            },
            hour,
            minute,
            false
        );
        
        timePickerDialog.show();
    }
    
    /**
     * Updates the task with new information.
     */
    private void updateTask() {
        String taskName = binding.tilTaskName.getEditText().getText().toString().trim();
        
        if (taskName.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_task_name_empty), Toast.LENGTH_SHORT).show();
            return;
        }
        
        Task updatedTask = currentTask.copy(
            null, // Keep task ID
            taskName,
            selectedCalendar.getTimeInMillis(),
            -1 // Keep remind later count
        );
        
        if (taskRepository.updateTask(updatedTask)) {
            Toast.makeText(this, getString(R.string.task_updated_successfully), Toast.LENGTH_SHORT).show();
            
            // Don't trigger immediate notification check when updating a task
            // The periodic worker (every 15 minutes) will handle notifications
            // This prevents notifications from triggering immediately after update
            
            finish();
        } else {
            Toast.makeText(this, getString(R.string.error_task_update_failed), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Deletes the task after confirmation (Bonus Feature).
     */
    private void deleteTask() {
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_delete_task_title))
            .setMessage(getString(R.string.dialog_delete_task_message))
            .setPositiveButton(getString(R.string.dialog_delete_button), (dialog, which) -> {
                String taskId = currentTask.getTaskId();
                if (taskRepository.deleteTask(taskId)) {
                    // Cancel any pending notifications for this task
                    TaskNotificationScheduler.cancelTaskNotifications(this, taskId);
                    
                    // Cancel any active notifications for this task
                    android.app.NotificationManager notificationManager = 
                        (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                    if (notificationManager != null) {
                        // Cancel notification using task ID hash
                        notificationManager.cancel(Math.abs(taskId.hashCode() % 1000));
                    }
                    
                    Toast.makeText(this, getString(R.string.task_deleted_successfully), Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, getString(R.string.error_task_delete_failed), Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton(getString(R.string.dialog_cancel_button), null)
            .show();
    }
    
    /**
     * Handles "Remind Me Later" action for the task.
     * Updates the task's due date to 5 minutes later and increments the remind count.
     * Schedules a notification for 5 minutes later.
     */
    private void remindLater() {
        if (!currentTask.canRemindLater()) {
            Toast.makeText(
                this,
                getString(R.string.remind_me_later_limit_reached),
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
        Task updatedTask = currentTask.copy(
            null, // Keep task ID
            null, // Keep task name
            newDueDate,
            currentTask.getRemindLaterCount() + 1
        );
        
        if (taskRepository.updateTask(updatedTask)) {
            currentTask = updatedTask;
            
            // Schedule notification for 5 minutes later
            TaskNotificationScheduler.scheduleOneTimeNotification(
                this,
                currentTask.getTaskId(),
                REMIND_LATER_DELAY_MINUTES
            );
            
            // Update UI
            selectedCalendar.setTimeInMillis(newDueDate);
            SimpleDateFormat dateFormat = new SimpleDateFormat(
                getString(R.string.date_format),
                Locale.getDefault()
            );
            binding.tvDueDate.setText(dateFormat.format(selectedCalendar.getTime()));
            
            SimpleDateFormat timeFormat = new SimpleDateFormat(
                getString(R.string.time_format),
                Locale.getDefault()
            );
            binding.tvDueTime.setText(timeFormat.format(selectedCalendar.getTime()));
            
            // Update remind count display and button visibility
            updateRemindCountDisplay();
            updateRemindLaterButton();
            
            Toast.makeText(
                this,
                getString(R.string.remind_later_success, REMIND_LATER_DELAY_MINUTES),
                Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(
                this,
                getString(R.string.remind_later_failed),
                Toast.LENGTH_SHORT
            ).show();
        }
    }
    
}

