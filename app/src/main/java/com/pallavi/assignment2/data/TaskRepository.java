package com.pallavi.assignment2.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository class for managing Task persistence using SharedPreferences.
 * This class handles saving, loading, updating, and deleting tasks.
 * 
 * @param context Application context for accessing SharedPreferences
 */
public class TaskRepository {
    
    private static final String PREFS_NAME = "TaskManagerPrefs";
    private static final String TASKS_KEY = "tasks";
    
    private SharedPreferences sharedPreferences;
    private Gson gson;
    
    /**
     * Constructor for TaskRepository.
     * 
     * @param context Application context for accessing SharedPreferences
     */
    public TaskRepository(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
    }
    
    /**
     * Saves a list of tasks to SharedPreferences.
     * 
     * @param tasks List of tasks to save
     */
    public void saveTasks(List<Task> tasks) {
        String json = gson.toJson(tasks);
        sharedPreferences.edit().putString(TASKS_KEY, json).apply();
    }
    
    /**
     * Loads all tasks from SharedPreferences.
     * 
     * @return List of tasks, empty list if no tasks exist
     */
    public List<Task> loadTasks() {
        String json = sharedPreferences.getString(TASKS_KEY, null);
        if (json != null) {
            Type type = new TypeToken<List<Task>>(){}.getType();
            List<Task> tasks = gson.fromJson(json, type);
            return tasks != null ? tasks : new ArrayList<>();
        } else {
            return new ArrayList<>();
        }
    }
    
    /**
     * Adds a new task to the repository.
     * 
     * @param task Task to add
     * @return true if task was added successfully, false if task ID already exists
     */
    public boolean addTask(Task task) {
        List<Task> tasks = new ArrayList<>(loadTasks());
        for (Task t : tasks) {
            if (t.getTaskId().equals(task.getTaskId())) {
                return false; // Task ID already exists
            }
        }
        tasks.add(task);
        saveTasks(tasks);
        return true;
    }
    
    /**
     * Updates an existing task in the repository.
     * 
     * @param task Task to update
     * @return true if task was updated successfully, false if task ID not found
     */
    public boolean updateTask(Task task) {
        List<Task> tasks = new ArrayList<>(loadTasks());
        int index = -1;
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getTaskId().equals(task.getTaskId())) {
                index = i;
                break;
            }
        }
        if (index == -1) {
            return false; // Task not found
        }
        tasks.set(index, task);
        saveTasks(tasks);
        return true;
    }
    
    /**
     * Deletes a task from the repository.
     * 
     * @param taskId ID of the task to delete
     * @return true if task was deleted successfully, false if task ID not found
     */
    public boolean deleteTask(String taskId) {
        List<Task> tasks = new ArrayList<>(loadTasks());
        boolean removed = false;
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getTaskId().equals(taskId)) {
                tasks.remove(i);
                removed = true;
                break;
            }
        }
        if (removed) {
            saveTasks(tasks);
        }
        return removed;
    }
    
    /**
     * Gets a task by its ID.
     * 
     * @param taskId ID of the task to retrieve
     * @return Task if found, null otherwise
     */
    public Task getTaskById(String taskId) {
        List<Task> tasks = loadTasks();
        for (Task task : tasks) {
            if (task.getTaskId().equals(taskId)) {
                return task;
            }
        }
        return null;
    }
    
    /**
     * Gets all tasks that are due within the next hour.
     * 
     * @return List of tasks due within next hour
     */
    public List<Task> getTasksDueWithinNextHour() {
        List<Task> allTasks = loadTasks();
        List<Task> dueTasks = new ArrayList<>();
        for (Task task : allTasks) {
            if (task.isDueWithinNextHour()) {
                dueTasks.add(task);
            }
        }
        return dueTasks;
    }
    
    /**
     * Generates a unique task ID based on current timestamp.
     * 
     * @return Unique task ID string
     */
    public String generateUniqueTaskId() {
        return "TASK_" + System.currentTimeMillis();
    }
}

