package DiplomIot.service;

import DiplomIot.entity.AuditLog;
import DiplomIot.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.time.LocalDateTime;

@Service
public class AuditService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    public void log(String action, String description, String entityType, Long entityId, boolean success) {
        AuditLog auditLog = new AuditLog();

        // Получаем текущего пользователя
        String username = "ANONYMOUS";
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            username = SecurityContextHolder.getContext().getAuthentication().getName();
        }

        // Получаем IP адрес
        String ipAddress = "UNKNOWN";
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
            ipAddress = request.getRemoteAddr();
        } catch (Exception e) {
            // Игнорируем если не в контексте запроса
        }

        auditLog.setUsername(username);
        auditLog.setAction(action);
        auditLog.setDescription(description);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setIpAddress(ipAddress);
        auditLog.setSuccess(success);

        auditLogRepository.save(auditLog);
    }

    // Упрощенные методы
    public void logLogin(String username, boolean success) {
        log("LOGIN",
                success ? "Successful login" : "Failed login attempt",
                "USER", null, success);
    }

    public void logLogout(String username) {
        log("LOGOUT", "User logged out", "USER", null, true);
    }

    public void logDataAccess(String username, String entityType, Long entityId) {
        log("DATA_ACCESS", "Accessed " + entityType, entityType, entityId, true);
    }

    public void logDataModification(String username, String action, String entityType, Long entityId) {
        log(action, action + " " + entityType, entityType, entityId, true);
    }
}
