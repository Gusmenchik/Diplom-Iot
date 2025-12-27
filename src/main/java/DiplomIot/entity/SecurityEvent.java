package DiplomIot.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "security_events")
@Data
public class SecurityEvent {

    public enum EventType {
        BRUTEFORCE_ATTEMPT,
        RATE_LIMIT_EXCEEDED,
        SUSPICIOUS_ACTIVITY,
        MULTIPLE_FAILED_LOGINS
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType eventType;

    @Column(nullable = false)
    private String ipAddress;

    @Column
    private String username;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean blocked = false;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}
