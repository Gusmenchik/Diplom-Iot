package DiplomIot.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Data
public class Alert {

    public enum AlertType {
        HIGH_CONSUMPTION,     // Высокое потребление энергии
        DEVICE_OFFLINE,       // Устройство offline
        BRUTEFORCE_ATTEMPT,   // Попытка брутфорса
        UNAUTHORIZED_ACCESS,  // Неавторизованный доступ
        DEVICE_TAMPERING,     // Подозрительная активность устройства
        SECURITY_BREACH,      // Нарушение безопасности
        SYSTEM_ERROR          // Ошибка системы
    }

    public enum AlertSeverity {
        LOW,      // Информационное
        MEDIUM,   // Предупреждение
        HIGH,     // Ошибка
        CRITICAL  // Критическое
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertSeverity severity;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(length = 1000)
    private String details;

    @Column
    private Long deviceId; // Ссылка на устройство (если связано)

    @Column
    private String username; // Ссылка на пользователя (если связано)

    @Column(nullable = false)
    private String ipAddress;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private Boolean resolved = false;

    @Column
    private LocalDateTime resolvedAt;

    @Column
    private String resolvedBy;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}