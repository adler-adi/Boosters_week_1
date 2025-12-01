package FileSystem;

import Task.Task;
import Task.TaskQueue;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class FileStorage {
    private String basePath = "taskflow_data";
    private String tasksDir = basePath + "/tasks";
    private String backupDir = basePath + "/backup";

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT); // pretty JSON


    private static final Logger logger = LoggerFactory.getLogger(FileStorage.class);



    // singleton
    private static volatile  FileStorage instance;

    private FileStorage(String basePath) {
        this.basePath = basePath;
        this.tasksDir = basePath + "/" + "tasks";
        this.backupDir = basePath + "/" + "backup";

        try {
            createDirectories();
        } catch (IOException e) {
            throw new RuntimeException("unable to create directories - terminating!!!");
        }
    };

    public synchronized static FileStorage initialize(String basePath) {
        if (instance == null) {
            synchronized (FileStorage.class) {
                if (instance == null) {
                    instance = new FileStorage(basePath);
                }
            }
        }
        return instance;
    }

    public synchronized static FileStorage getInstance() {
        if (instance == null) {
            throw new IllegalStateException("TaskStorage not initialized. Call initialize() first.");
        }
        return instance;
    }

    private synchronized void createDirectories() throws IOException {
        Files.createDirectories(Path.of(basePath));
        Files.createDirectories(Path.of(tasksDir));
        Files.createDirectories(Path.of(backupDir));
    }

    public synchronized String getTaskFilePath(String taskId) {
        return tasksDir + "/" + taskId.substring(0, 2) + "/" + taskId + ".json";
    }

    public synchronized boolean saveTask(Task input) {
        String fileName = getTaskFilePath(input.getID());
        File file = new File(fileName);

        try {
            File parentDir = file.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                boolean created = parentDir.mkdirs();
                if (!created) {
                    logger.error("Could not create directory path for file: {}", fileName);
                    return false;
                }
            }
            mapper.writeValue(new File(fileName), input);
        } catch (IOException e) {
            logger.error("Cannot save task with ID {}. Error is: {}", input.getID(), e.getMessage());
            return false;
        }
        return true;
    }

    public synchronized Optional<Task> loadTask(String taskId) {
        String fileName = getTaskFilePath(taskId);
        File file = new File(fileName);
        if (!file.exists()) {
            logger.error("File {} does not exist.", fileName);
            return Optional.empty();
        }

        try {
            Task task = mapper.readValue(file, Task.class);
            return Optional.ofNullable(task);
        } catch(IOException e) {
            logger.error("File {} cannot be read. Exception is: {}", fileName, e.getMessage());
            return Optional.empty();
        }
    }

    public synchronized boolean deleteFile(String taskId) {
        String fileName = getTaskFilePath(taskId);

        File taskFile = new File(fileName);

        if (!taskFile.exists()) {
            logger.error("File for task with ID {} does not exist!!", taskId);
            return false;
        }

        File parentDir = taskFile.getParentFile();

        if (!taskFile.delete()) {
            logger.error("Cannot delete file for task with ID {}", taskId);
            return false;
        }

        if (!parentDir.delete()) {
            logger.error("Cannot delete parent directory for task with ID {}", taskId);
            return false;
        }

        return true;
    }

    public synchronized List<String> retrieveAllTaskIds() {
        Path taskFirectory = Paths.get(tasksDir);

        try (Stream<Path> stream = Files.walk(taskFirectory)) {
            List<String> fileNames = stream
                    .filter(Files::isRegularFile)           // only files
                    .filter(p -> p.toString().endsWith(".json")) // only JSON files
                    .map(p -> p.getFileName().toString())   // get file name with extension
                    .map(name -> name.substring(0, name.length() - 5)) // remove ".json"
                    .collect(Collectors.toList());

            return fileNames;
        } catch (IOException e) {
            logger.error("Cannot retrieve Task IDs. Error is: {}", e.getMessage());
        }

        return null;
    }

    public synchronized String backupAllTasks() {
        String fileName = new String(backupDir + "/backup" + Instant.now().toString() + ".json");
        List<Task> taskList = TaskQueue.getInstance().retrieveAllTasks();

        try {
            mapper.writeValue((Path.of(fileName)).toFile(), taskList);
        } catch (IOException e) {
            logger.error("Cannot write to backup file {}} due to error: {}", fileName, e.getMessage());
            return "";
        }
        return fileName;
    }

    public synchronized int restoreFromBackup(String backupFileName) {
        TaskQueue que = TaskQueue.getInstance();

        int counter = 0;
        try {
            if (backupFileName != null && Files.exists(Path.of(backupFileName))) {
                List<Task> tasks = mapper.readValue(
                        Path.of(backupFileName).toFile(),
                        new TypeReference<ArrayList<Task>>() {
                        });

                // clearing queue from existing objects
                que.clear();

                for (Task task : tasks) {
                    que.enqueue(task);
                }

            counter = tasks.size();
                }
        } catch (IOException e) {
            logger.error("Could not load from backup file {} no objects restored. Error: {}",
                    backupFileName, e.getMessage());

            return 0;
        }

        return counter;
    }

    public synchronized String getLatestBackupFileName() {
        File dir = new File(backupDir);

        File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
        if (files == null || files.length == 0) {
            logger.warn("No backup files found in {}", backupDir);
            return null;
        }

        File latest = Arrays.stream(files)
                .max(Comparator.comparingLong(File::lastModified))
                .orElse(null);

        if (latest == null) {
            logger.warn("No valid backup file found in {}", backupDir);
            return null;
        }

        logger.info("Latest backup file detected: {}", latest.getName());
        return latest.getAbsolutePath();
    }
}
