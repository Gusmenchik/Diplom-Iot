package DiplomIot.security;

import DiplomIot.entity.SecurityEvent;
import DiplomIot.repository.SecurityEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class BruteforceDetectionService {

    @Autowired
    private SecurityEventRepository securityEventRepository;

    private final ConcurrentHashMap<String, Integer> failedAttempts = new ConcurrentHashMap<>();
    private final int MAX_FAILED_ATTEMPTS = 5; // 5 неудачных попыток
    private final int BLOCK_DURATION_MINUTES = 15; // Блокировка на 15 минут

    // Регистрация неудачной попытки входа
    public void recordFailedLogin(String username, HttpServletRequest request) {
        String ip = getClientIp(request);

        // Увеличиваем счетчик неудачных попыток
        int attempts = failedAttempts.getOrDefault(ip, 0) + 1;
        failedAttempts.put(ip, attempts);

        // Создаем событие безопасности
        SecurityEvent event = new SecurityEvent();
        event.setEventType(SecurityEvent.EventType.MULTIPLE_FAILED_LOGINS);
        event.setIpAddress(ip);
        event.setUsername(username);
        event.setDescription("Failed login attempt #" + attempts + " from IP: " + ip);

        securityEventRepository.save(event);

        // Если превышен лимит - блокируем
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            blockIp(ip, "Too many failed login attempts");
        }
    }

    // Сброс счетчика при успешном входе
    public void recordSuccessfulLogin(String username, HttpServletRequest request) {
        String ip = getClientIp(request);
        failedAttempts.remove(ip); // Сбрасываем счетчик
    }

    // Проверка заблокирован ли IP
    public boolean isIpBlocked(String ip) {
        LocalDateTime fifteenMinutesAgo = LocalDateTime.now().minusMinutes(BLOCK_DURATION_MINUTES);
        List<SecurityEvent> recentEvents = securityEventRepository
                .findByIpAddressAndTimestampAfter(ip, fifteenMinutesAgo);

        // Если в последние 15 минут было событие блокировки
        return recentEvents.stream()
                .anyMatch(e -> e.isBlocked() &&
                        e.getEventType() == SecurityEvent.EventType.MULTIPLE_FAILED_LOGINS);
    }

    // Блокировка IP
    private void blockIp(String ip, String reason) {
        SecurityEvent event = new SecurityEvent();
        event.setEventType(SecurityEvent.EventType.BRUTEFORCE_ATTEMPT);
        event.setIpAddress(ip);
        event.setDescription("IP blocked: " + reason);
        event.setBlocked(true);

        securityEventRepository.save(event);
        failedAttempts.put(ip, MAX_FAILED_ATTEMPTS); // Устанавливаем максимальное значение
    }

    // Получение IP клиента
    private String getClientIp(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");

        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getRemoteAddr();
        }

        // Если всё равно localhost IPv6
        if ("0:0:0:0:0:0:0:1".equals(ipAddress) || "127.0.0.1".equals(ipAddress)) {
            ipAddress = "localhost-test";
        }

        return ipAddress;
    }

    // Получение количества неудачных попыток
    public int getFailedAttempts(String ip) {
        return failedAttempts.getOrDefault(ip, 0);
    }
}
