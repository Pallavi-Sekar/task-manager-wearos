package com.pallavi.assignment2;

import android.app.Application;
import android.content.Intent;
import android.os.Build;
import com.pallavi.assignment2.notification.TaskNotificationScheduler;
import com.pallavi.assignment2.notification.TaskNotificationService;

/**
 * Application class for the Task Manager app.
 * This class is used for application-level initialization.
 */
public class TaskManagerApplication extends Application {
    
    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize WorkManager with custom configuration if needed
        // WorkManager is automatically initialized, but we can customize it here
        
        // Schedule periodic notification checks
        // WorkManager handles background execution automatically, even when app is killed
        // No need for persistent foreground service - WorkManager handles everything
        TaskNotificationScheduler.schedulePeriodicCheck(this);
    }
}

