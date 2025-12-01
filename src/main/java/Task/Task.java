package Task;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Task implements Comparable<Task> {
    public enum StatusOfTask {
        PENDING("pending"),
        PROCESSING("processing"),
        COMPLETED("completed"),
        FAILED("failed");

        private final String displayName;


        StatusOfTask(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName; // optional, but nice
        }
    }

    private UUID id;
    private String name;
    private int priority;
    private StatusOfTask status;
    private Map<String,String> payload;
    private Instant createdOn;
    private Instant updatedOn;
    private boolean active;

    private static final Logger logger = LoggerFactory.getLogger(Task.class);



    public Task(@JsonProperty("name")String name,
                @JsonProperty("priority")int priority,
                @JsonProperty("active")boolean active) {
        this.name = name;
        this.priority = priority;
        this.active = active;
        this.id = UUID.randomUUID();
        this.status = StatusOfTask.PENDING;
        this.payload = new HashMap<>();
        this.createdOn = Instant.now();
        this.updatedOn = Instant.now();
    }

    public StatusOfTask getStatus() {
        return status;
    }

    public void setStatus(StatusOfTask status) {
        this.status = status;
        updatedOn = Instant.now();
    }

    public String getname() {
        return name;
    }

    public String getID() {
        return id.toString();
    }

    public int getPriority() {
        return priority;
    }

    public void addValToPayload(String key, String value) {
        payload.put(key, value);
        updatedOn = Instant.now();
    }

    public String getValueFromPayload(String key) {
        return payload.get(key);
    }

    public boolean isActive() {
        return active;
    }

    public void setInactive() {
        active = false;
    }

    @Override
    public int compareTo(Task other) {
        return Integer.compare(this.priority, other.priority);
    }
}
