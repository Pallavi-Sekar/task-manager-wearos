package com.pallavi.assignment2.presentation;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.widget.Toast;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.pallavi.assignment2.R;
import com.pallavi.assignment2.data.Task;
import com.pallavi.assignment2.data.TaskRepository;
import com.pallavi.assignment2.databinding.ActivityAddTaskBinding;
import com.pallavi.assignment2.notification.TaskNotificationScheduler;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/**
 * Activity for adding a new task to the Task Manager.
 * This activity allows users to:
 * - Enter a unique task ID
 * - Enter task name using voice input or text
 * - Select due date and time
 * - Save the task to persistent storage
 */
public class AddTaskActivity extends AppCompatActivity {
    
    private ActivityAddTaskBinding binding;
    private TaskRepository taskRepository;
    private Calendar selectedCalendar;
    private boolean dateSelected = false;
    private boolean timeSelected = false;
    
    private static final int REQUEST_CODE_RECORD_AUDIO_PERMISSION = 101;
    private static final String TAG = "AddTaskActivity";
    
    // Activity Result Launcher for voice input
    private ActivityResultLauncher<Intent> voiceInputLauncher;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize ViewBinding
        binding = ActivityAddTaskBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Initialize TaskRepository
        taskRepository = new TaskRepository(this);
        
        // Initialize calendar
        selectedCalendar = Calendar.getInstance();
        
        // Initialize voice input launcher
        initializeVoiceInputLauncher();
        
        // Set up click listeners
        setupClickListeners();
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
                            binding.etTaskName.setText(recognizedText);
                            Toast.makeText(
                                AddTaskActivity.this,
                                "Voice input received: " + recognizedText,
                                Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            Toast.makeText(
                                AddTaskActivity.this,
                                "No speech recognized",
                                Toast.LENGTH_SHORT
                            ).show();
                        }
                    } else if (result.getResultCode() == Activity.RESULT_CANCELED) {
                        Toast.makeText(
                            AddTaskActivity.this,
                            "Voice input cancelled",
                            Toast.LENGTH_SHORT
                        ).show();
                    }
                }
            }
        );
    }
    
    /**
     * Sets up click listeners for all interactive elements.
     */
    private void setupClickListeners() {
        // Voice input button - launches speech recognition
        binding.btnVoiceInput.setOnClickListener(v -> {
            if (hasRecordAudioPermission()) {
                startVoiceInput();
            } else {
                requestRecordAudioPermission();
            }
        });
        
        // Date picker button
        binding.btnSelectDate.setOnClickListener(v -> showDatePicker());
        
        // Time picker button
        binding.btnSelectTime.setOnClickListener(v -> showTimePicker());
        
        // Save task button
        binding.btnSaveTask.setOnClickListener(v -> saveTask());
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
     * Starts voice input for task name using Android's speech recognition.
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
    
    private boolean hasRecordAudioPermission() {
        return ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED;
    }
    
    private void requestRecordAudioPermission() {
        ActivityCompat.requestPermissions(
            this,
            new String[]{android.Manifest.permission.RECORD_AUDIO},
            REQUEST_CODE_RECORD_AUDIO_PERMISSION
        );
    }
    
    /**
     * Shows date picker dialog for selecting due date.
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
                
                // If the selected date is today, ensure time is set to at least 1 minute in the future
                Calendar today = Calendar.getInstance();
                today.set(Calendar.HOUR_OF_DAY, 0);
                today.set(Calendar.MINUTE, 0);
                today.set(Calendar.SECOND, 0);
                today.set(Calendar.MILLISECOND, 0);
                
                Calendar selectedDate = Calendar.getInstance();
                selectedDate.set(Calendar.YEAR, selectedYear);
                selectedDate.set(Calendar.MONTH, selectedMonth);
                selectedDate.set(Calendar.DAY_OF_MONTH, selectedDay);
                selectedDate.set(Calendar.HOUR_OF_DAY, 0);
                selectedDate.set(Calendar.MINUTE, 0);
                selectedDate.set(Calendar.SECOND, 0);
                selectedDate.set(Calendar.MILLISECOND, 0);
                
                // If selected date is today, set time to at least 1 minute from now
                if (selectedDate.getTimeInMillis() == today.getTimeInMillis()) {
                    Calendar now = Calendar.getInstance();
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY));
                    selectedCalendar.set(Calendar.MINUTE, now.get(Calendar.MINUTE) + 1);
                    selectedCalendar.set(Calendar.SECOND, 0);
                    selectedCalendar.set(Calendar.MILLISECOND, 0);
                } else {
                    // For future dates, set to a default time (e.g., 9:00 AM)
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, 9);
                    selectedCalendar.set(Calendar.MINUTE, 0);
                    selectedCalendar.set(Calendar.SECOND, 0);
                    selectedCalendar.set(Calendar.MILLISECOND, 0);
                }
                
                dateSelected = true;
                
                // Update date display
                SimpleDateFormat dateFormat = new SimpleDateFormat(
                    getString(R.string.date_format),
                    Locale.getDefault()
                );
                binding.tvDueDate.setText(dateFormat.format(selectedCalendar.getTime()));
                
                // Update time display if time was already selected
                if (timeSelected) {
                    SimpleDateFormat timeFormat = new SimpleDateFormat(
                        getString(R.string.time_format),
                        Locale.getDefault()
                    );
                    binding.tvDueTime.setText(timeFormat.format(selectedCalendar.getTime()));
                }
            },
            year,
            month,
            day
        );
        
        // Set minimum date to today
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        datePickerDialog.show();
    }
    
    /**
     * Shows time picker dialog for selecting due time.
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
                
                // If the selected date is today, ensure the selected time is at least 1 minute in the future
                Calendar now = Calendar.getInstance();
                Calendar selectedDateTime = (Calendar) selectedCalendar.clone();
                
                // Check if selected date is today
                Calendar today = Calendar.getInstance();
                today.set(Calendar.HOUR_OF_DAY, 0);
                today.set(Calendar.MINUTE, 0);
                today.set(Calendar.SECOND, 0);
                today.set(Calendar.MILLISECOND, 0);
                
                Calendar selectedDate = Calendar.getInstance();
                selectedDate.set(Calendar.YEAR, selectedCalendar.get(Calendar.YEAR));
                selectedDate.set(Calendar.MONTH, selectedCalendar.get(Calendar.MONTH));
                selectedDate.set(Calendar.DAY_OF_MONTH, selectedCalendar.get(Calendar.DAY_OF_MONTH));
                selectedDate.set(Calendar.HOUR_OF_DAY, 0);
                selectedDate.set(Calendar.MINUTE, 0);
                selectedDate.set(Calendar.SECOND, 0);
                selectedDate.set(Calendar.MILLISECOND, 0);
                
                if (selectedDate.getTimeInMillis() == today.getTimeInMillis()) {
                    // Selected date is today, ensure time is at least 1 minute in the future
                    long oneMinuteInMillis = 60 * 1000L;
                    long minimumTime = now.getTimeInMillis() + oneMinuteInMillis;
                    
                    if (selectedDateTime.getTimeInMillis() < minimumTime) {
                        // Adjust to 1 minute from now
                        selectedCalendar.setTimeInMillis(minimumTime);
                        selectedCalendar.set(Calendar.SECOND, 0);
                        selectedCalendar.set(Calendar.MILLISECOND, 0);
                    }
                }
                
                timeSelected = true;
                
                // Update time display
                SimpleDateFormat timeFormat = new SimpleDateFormat(
                    getString(R.string.time_format),
                    Locale.getDefault()
                );
                binding.tvDueTime.setText(timeFormat.format(selectedCalendar.getTime()));
            },
            hour,
            minute,
            false // 12-hour format
        );
        
        timePickerDialog.show();
    }
    
    /**
     * Validates input and saves the task to persistent storage.
     */
    private void saveTask() {
        String taskId = binding.etTaskId.getText().toString().trim();
        String taskName = binding.etTaskName.getText().toString().trim();
        
        // Validate task ID
        if (taskId.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_task_id_empty), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Validate task name
        if (taskName.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_task_name_empty), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Validate date and time
        if (!dateSelected) {
            Toast.makeText(this, getString(R.string.error_invalid_date), Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (!timeSelected) {
            Toast.makeText(this, getString(R.string.error_invalid_time), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Validate that selected date/time is in the future
        // Allow 1 minute buffer to account for timing between selection and validation
        long currentTime = System.currentTimeMillis();
        long oneMinuteInMillis = 60 * 1000L;
        if (selectedCalendar.getTimeInMillis() <= (currentTime + oneMinuteInMillis)) {
            Toast.makeText(this, getString(R.string.error_invalid_date), Toast.LENGTH_SHORT).show();
            return;
        }
        
        long dueDateMillis = selectedCalendar.getTimeInMillis();
        
        // Check if task ID already exists
        if (taskRepository.getTaskById(taskId) != null) {
            Toast.makeText(this, getString(R.string.error_task_id_exists), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create and save task
        Task task = new Task(taskId, taskName, dueDateMillis);
        
        if (taskRepository.addTask(task)) {
            Toast.makeText(this, getString(R.string.task_saved_successfully), Toast.LENGTH_SHORT).show();
            
            // Don't trigger immediate notification check when creating a new task
            // The periodic worker (every 15 minutes) will handle notifications
            // This prevents notifications from triggering immediately after creation
            
            finish();
        } else {
            Toast.makeText(this, getString(R.string.error_task_id_exists), Toast.LENGTH_SHORT).show();
        }
    }
    

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVoiceInput();
            } else {
                Toast.makeText(
                    this,
                    getString(R.string.error_record_audio_permission),
                    Toast.LENGTH_SHORT
                ).show();
            }
        }
    }
}

