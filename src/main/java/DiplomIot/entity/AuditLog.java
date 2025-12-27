package DiplomIot.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Data
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 50)
    private String action; // LOGIN, LOGOUT, CREATE, UPDATE, DELETE

    @Column(length = 500)
    private String description;

    @Column(length = 50)
    private String entityType; // USER, DEVICE, etc

    private Long entityId;

    @Column(length = 50)
    private String ipAddress;

    @Column(length = 1000)
    private String requestDetails;

    @Column
    private boolean success;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}
