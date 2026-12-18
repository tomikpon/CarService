package carservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class OrderEvent {

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "type", nullable = false, length = 32)
    private String type;

    @Column(name = "description", nullable = false, length = 500)
    private String description;
}
