package Task;

import FileSystem.FileStorage;
import Shared.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

import static Shared.Constants.EMPTY_TASK;

public class TaskQueue {
    private final PriorityQueue<Task> queOfTasks = new PriorityQueue<>();
    private final Map<String, Task> listOfTasks = new HashMap<>();

    private static final Logger logger = LoggerFactory.getLogger(TaskQueue.class);


    // making the queue a singleton
    private TaskQueue() {}  // private constructor

    private static class Holder {
        private static final TaskQueue INSTANCE = new TaskQueue();
    }

    public synchronized static TaskQueue getInstance() {
        return Holder.INSTANCE;
    }

    public synchronized static void initialize() {
        loadDataFromBackup();
    }


    private synchronized static void loadDataFromBackup() {
        FileStorage.initialize(Constants.DEFAULT_FILE_PATH);
        FileStorage fileStorage = FileStorage.getInstance();
        fileStorage.restoreFromBackup(fileStorage.getLatestBackupFileName());
    }
    // queue methods
    public synchronized String enqueue(Task newTask) {
        if (listOfTasks.containsKey(newTask.getID())) {
            logger.info("Task with ID {} already exists!", newTask.getID());
            return newTask.getID();
        }

        if (listOfTasks.put(newTask.getID(), newTask)  != null) {
            logger.error("Unable to add task {} with ID {} to map.", newTask.getname(), newTask.getID()) ;
            return Constants.EMPTY_TASK_ID;
        }

        if (newTask.isActive() && !queOfTasks.add(newTask)) {
            logger.error("Unable to enqueue task {} with ID {}", newTask.getname(), newTask.getID() );
            listOfTasks.remove(newTask.getID());
            return Constants.EMPTY_TASK_ID;
        }


        return newTask.getID();
    }

    public synchronized Task dequeue() {
        if (queOfTasks.isEmpty()) {
            logger.error("Attempting to dequque an empty heap!");
            return EMPTY_TASK;
        }

        Task currentTask = queOfTasks.poll();
        currentTask.setInactive();

        return currentTask;
    }

    public synchronized Task getTask(String taskId) {
        return listOfTasks.get(taskId);
    }

    public synchronized boolean updateTaskStatus(String taskId, Task.StatusOfTask status) {
        if (listOfTasks.get(taskId) == EMPTY_TASK) {
            return false;
        }
        listOfTasks.get(taskId).setStatus(status);

        return true;
    }

    public synchronized ArrayList<Task> retrieveTasksByStatus( Task.StatusOfTask status) {
        return listOfTasks.values()
                .stream()
                .filter(task -> task.getStatus() == status)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public synchronized ArrayList<Task> retrieveAllTasks() {
        return new ArrayList<>(listOfTasks.values());
    }


    public synchronized void clear() {
        queOfTasks.clear();
        listOfTasks.clear();
    }

    public synchronized int size() {
        return queOfTasks.size();
    }

    public synchronized boolean isEmpty() {
        return queOfTasks.isEmpty();
    }
}
