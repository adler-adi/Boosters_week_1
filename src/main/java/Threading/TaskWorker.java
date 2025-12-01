package Threading;

import FileSystem.FileStorage;

import Shared.Constants;
import Task.Task;
import Task.TaskQueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class TaskWorker {
    private final TaskQueue taskQueue;
    private final FileStorage fileStorage;
    TaskProcessorInterface taskProcessor;

    private boolean running;
    private Thread workerThread;

    private static final Logger logger = LoggerFactory.getLogger(TaskWorker.class);

    public TaskWorker(TaskProcessorInterface taskProcessor) {
        taskQueue = TaskQueue.getInstance();

        FileStorage.initialize(Constants.DEFAULT_FILE_PATH);
        fileStorage = FileStorage.getInstance();

        this.taskProcessor = taskProcessor;

        running = false;
    }

    public void start() {
        if (!running) {
            running = true;
            workerThread = new Thread(this::workerLoop, "TaskWorker-Thread");
            workerThread.start();
            logger.info("Worker thread started");
        }
    }

    public void stop() {
        running = false;
        if (workerThread != null) {
            workerThread.interrupt();
            try {
                workerThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        logger.info("Worker thread stopped");
    }

    private void workerLoop() {
        while (running) {
            try {
                Task task = taskQueue.dequeue();
                if (task == Constants.EMPTY_TASK) {
                    Thread.sleep(100);
                    continue;
                }

                task.setStatus(Task.StatusOfTask.PROCESSING);

                boolean success = taskProcessor.process(task);

                if (success) {
                    task.setStatus(Task.StatusOfTask.COMPLETED);
                } else {
                    task.setStatus(Task.StatusOfTask.FAILED);
                }

                fileStorage.saveTask(task);

                if (taskQueue.isEmpty()) {
                    running = false;
                }

            } catch (InterruptedException e) {
                logger.info("Worker thread interrupted");
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                logger.error("Error processing task {}", e.getMessage());
            }
        }
    }

}
