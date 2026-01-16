package DiplomIot.service;

import DiplomIot.entity.AuditLog;
import DiplomIot.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.time.LocalDateTime;

@Service
public class AuditService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    // Основной метод логирования с явным указанием username
    public void log(String action, String description, String entityType,
                    Long entityId, boolean success, String username) {

        AuditLog auditLog = new AuditLog();

        // Используем переданный username, если null - "SYSTEM"
        auditLog.setUsername(username != null ? username : "SYSTEM");
        auditLog.setAction(action);
        auditLog.setDescription(description);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setSuccess(success);

        // Получаем IP адрес из запроса
        String ipAddress = "UNKNOWN";
        try {
            HttpServletRequest request = ((ServletRequestAttributes)
                    RequestContextHolder.currentRequestAttributes()).getRequest();
            ipAddress = request.getRemoteAddr();

            // Конвертируем IPv6 localhost в IPv4 для читаемости
            if ("0:0:0:0:0:0:0:1".equals(ipAddress)) {
                ipAddress = "127.0.0.1";
            }
        } catch (Exception e) {
            // Если не в контексте HTTP запроса (например, при запуске MQTT)
            ipAddress = "INTERNAL";
        }
        auditLog.setIpAddress(ipAddress);

        auditLogRepository.save(auditLog);
    }

    // Перегруженный метод для обратной совместимости (будет использовать SecurityContext)
    public void log(String action, String description, String entityType,
                    Long entityId, boolean success) {
        // Пытаемся получить username из SecurityContext
        String username = "SYSTEM";
        try {
            if (org.springframework.security.core.context.SecurityContextHolder.getContext() != null &&
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication() != null) {
                username = org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication().getName();
                if ("anonymousUser".equals(username)) {
                    username = "GUEST";
                }
            }
        } catch (Exception e) {
            username = "SYSTEM";
        }

        log(action, description, entityType, entityId, success, username);
    }

    // Специализированные методы

    public void logLogin(String username, boolean success) {
        log("LOGIN",
                success ? "Successful login" : "Failed login attempt",
                "USER", null, success, username);
    }

    public void logLogout(String username) {
        log("LOGOUT", "User logged out", "USER", null, true, username);
    }

    public void logDataAccess(String username, String entityType, Long entityId) {
        log("DATA_ACCESS", "Accessed " + entityType, entityType, entityId, true, username);
    }

    public void logDataModification(String username, String action,
                                    String entityType, Long entityId) {
        log(action, action + " " + entityType, entityType, entityId, true, username);
    }

    public void logSecurityEvent(String username, String eventType,
                                 String details, boolean blocked) {
        String action = blocked ? "SECURITY_BLOCK" : "SECURITY_EVENT";
        String description = eventType + ": " + details;
        log(action, description, "SECURITY", null, !blocked, username);
    }
}
