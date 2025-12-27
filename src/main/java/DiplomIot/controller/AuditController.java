package DiplomIot.controller;

import DiplomIot.entity.AuditLog;
import DiplomIot.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/audit")
@PreAuthorize("hasRole('ADMIN')") // Только для админов
public class AuditController {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping("/all")
    public List<AuditLog> getAllLogs() {
        return auditLogRepository.findAll();
    }

    @GetMapping("/user/{username}")
    public List<AuditLog> getUserLogs(@PathVariable String username) {
        return auditLogRepository.findByUsernameOrderByTimestampDesc(username);
    }

    @GetMapping("/action/{action}")
    public List<AuditLog> getLogsByAction(@PathVariable String action) {
        return auditLogRepository.findByActionOrderByTimestampDesc(action);
    }
}
