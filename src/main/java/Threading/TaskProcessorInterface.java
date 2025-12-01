package Threading;

import Task.Task;

@FunctionalInterface
public interface TaskProcessorInterface {
    public boolean process(Task task);
}
