package SimpleTaskWorkflow;

import FileSystem.FileStorage;
import Shared.Constants;
import Task.Task;
import Task.TaskQueue;
import Threading.BasicTaskProcessor;
import Threading.TaskWorker;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class TaskWorkflowTest {
    private final int numOfProcesses;
    private final TaskQueue queue;
    private final FileStorage fileStorage;
    private final TaskWorker taskWorker;

    private static final Logger logger = LoggerFactory.getLogger(TaskWorkflowTest.class);


    public TaskWorkflowTest() {
        this.numOfProcesses = Constants.NUM_OF_PROCESSES;
        TaskQueue.initialize();
        queue = TaskQueue.getInstance();

        FileStorage.initialize(Constants.DEFAULT_FILE_PATH);
        fileStorage = FileStorage.getInstance();

        taskWorker = new TaskWorker(new BasicTaskProcessor());

        generateSampleQue();
    }



    private void generateSampleQue() {
        ArrayList<String> taskNames = new ArrayList<>(List.of("Process user registration", "Send welcome email",
                "Generate report", "Backup database", "Update user profile", "Send notification", "Process payment",
                "Generate invoice", "Update inventory", "Send marketing email"));

        for (int i = 0 ; i < numOfProcesses ; i++) {
            String taskName = taskNames.get(ThreadLocalRandom.current().nextInt(0, taskNames.size()));
            int priority = ThreadLocalRandom.current().nextInt(1, 6);

            Task currentTask = new Task(taskName, priority, true);
            currentTask.addValToPayload("user", "user_" + i);
            currentTask.addValToPayload("data", "sample_data_" + i);
            currentTask.addValToPayload("time_stamp", Instant.now().toString());

            String currentTaskID = queue.enqueue(currentTask);

            if (currentTaskID != Constants.EMPTY_TASK_ID) {
                logger.info("Created task " + currentTask.getname() + " ID " + currentTask.getID() +
                        " with priority " + currentTask.getPriority());
            } else {
                logger.error("Unable to add task " + currentTask.getname() + " ID " + currentTask.getID() +
                        " with priority " + currentTask.getPriority());
            }
        }
    }

    @Test
    public void workflowDemo() {
        logger.info("starting Demo");
        logger.info("Que size is {}" + queue.size());

        logger.info("Starting worker que");
        taskWorker.start();

        logger.info("processing tasks");
        while ( queue.size() > 0) {
            ArrayList<Task> pending = queue.retrieveTasksByStatus(Task.StatusOfTask.PENDING);
            ArrayList<Task> processing = queue.retrieveTasksByStatus(Task.StatusOfTask.PROCESSING);
            ArrayList<Task> failed = queue.retrieveTasksByStatus(Task.StatusOfTask.FAILED);
            ArrayList<Task> completed = queue.retrieveTasksByStatus(Task.StatusOfTask.COMPLETED);

            logger.info("Pending tasks: {}, processing tasks: {}, failed tasks{}, completed tasks()", pending.size(),
                    processing.size(), failed.size(), completed.size());

            try {
                Thread.sleep(2000);  // 2000 milliseconds = 2 seconds
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        logger.info("Stopping worker");
        taskWorker.stop();

        logger.info("Final results, total tasks processed is {}", fileStorage.retrieveAllTaskIds().size());

        logger.info("Total tasks successed: {}, total files failed: {}",
                queue.retrieveTasksByStatus(Task.StatusOfTask.COMPLETED).size(),
                queue.retrieveTasksByStatus(Task.StatusOfTask.FAILED).size());

        String backupFileName = fileStorage.backupAllTasks();
        logger.info("Backup created in file {}", backupFileName);

        logger.info("Ending Demo");
    }
}
