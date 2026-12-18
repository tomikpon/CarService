package carservice.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDateTime;

@Embeddable
public class OrderEvent {

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "type", nullable = false, length = 32)
    private String type;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    protected OrderEvent() {
    }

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
