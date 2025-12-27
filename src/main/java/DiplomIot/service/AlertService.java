package DiplomIot.service;

import DiplomIot.entity.Alert;
import DiplomIot.repository.AlertRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class AlertService {

    @Autowired
    private AlertRepository alertRepository;

    // Создать алерт
    public Alert createAlert(Alert.AlertType type, Alert.AlertSeverity severity,
                             String message, String details, Long deviceId,
                             String username, String ipAddress) {

        Alert alert = new Alert();
        alert.setAlertType(type);
        alert.setSeverity(severity);
        alert.setMessage(message);
        alert.setDetails(details);
        alert.setDeviceId(deviceId);
        alert.setUsername(username);
        alert.setIpAddress(ipAddress != null ? ipAddress : "SYSTEM");
        alert.setResolved(false);

        return alertRepository.save(alert);
    }

    // Проверка высокого потребления (для MqttMessageListener)
    public void checkHighConsumption(String deviceSerial, Double consumption, String location) {
        if (consumption > 1000.0) { // порог
            createAlert(
                    Alert.AlertType.HIGH_CONSUMPTION,
                    Alert.AlertSeverity.HIGH,
                    String.format("High consumption: %.2f kWh at %s", consumption, location),
                    String.format("Device: %s\nConsumption: %.2f kWh\nThreshold: 1000.0 kWh",
                            deviceSerial, consumption),
                    null, // deviceId пока null
                    null,
                    "MQTT"
            );
        }
    }

    // Пометить как решенный
    public void resolveAlert(Long alertId, String resolvedBy) {
        alertRepository.findById(alertId).ifPresent(alert -> {
            alert.setResolved(true);
            alert.setResolvedAt(LocalDateTime.now());
            alert.setResolvedBy(resolvedBy);
            alertRepository.save(alert);
        });
    }

    // Статистика
    public Map<String, Object> getAlertStats() {
        Map<String, Object> stats = new HashMap<>();

        LocalDateTime dayAgo = LocalDateTime.now().minusDays(1);

        stats.put("totalAlerts", alertRepository.count());
        stats.put("unresolvedAlerts", alertRepository.countUnresolvedSince(dayAgo));
        stats.put("alertsLast24h", alertRepository.countByTimestampAfter(dayAgo));

        return stats;
    }
}