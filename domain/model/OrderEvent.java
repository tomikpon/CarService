package carservice.domain.model;

import java.time.LocalDateTime;

public final class OrderEvent {

    private final LocalDateTime timestamp;
    private final String type;
    private final String description;

    public OrderEvent(LocalDateTime timestamp, String type, String description) {
        this.timestamp = timestamp;
        this.type = type;
        this.description = description;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }
}
