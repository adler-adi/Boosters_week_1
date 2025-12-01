package Threading;

import Task.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

public class BasicTaskProcessor implements TaskProcessorInterface{

    private static final Logger logger = LoggerFactory.getLogger(BasicTaskProcessor.class);

    public boolean process(Task task) {
        logger.info("Processing Task with Task ID {}", task.getID());
        try {
            Thread.sleep(100);
        } catch(InterruptedException e) {
            logger.error("Unable to put thread to sleep, error is {}",  e.getMessage());
        }

        Random random = new Random();

        if (random.nextDouble() < 0.1) {
            logger.error("Task {} failed during processing", task.getID());
            return false;
        }

        logger.info("Task {} processed successfully", task.getID());
        return true;
    }
}
