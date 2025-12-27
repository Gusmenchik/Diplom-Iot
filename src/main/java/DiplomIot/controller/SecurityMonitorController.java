package DiplomIot.controller;

import DiplomIot.entity.SecurityEvent;
import DiplomIot.repository.SecurityEventRepository;
import DiplomIot.security.BruteforceDetectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/security")
@PreAuthorize("hasRole('ADMIN')")
public class SecurityMonitorController {

    @Autowired
    private SecurityEventRepository securityEventRepository;

    @Autowired
    private BruteforceDetectionService bruteforceDetectionService;

    @GetMapping("/events")
    public List<SecurityEvent> getAllSecurityEvents() {
        return securityEventRepository.findAll();
    }

    @GetMapping("/events/blocked")
    public List<SecurityEvent> getBlockedEvents() {
        return securityEventRepository.findByBlockedTrue();
    }

    @GetMapping("/stats")
    public Map<String, Object> getSecurityStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalEvents = securityEventRepository.count();
        long blockedCount = securityEventRepository.findByBlockedTrue().size();

        stats.put("totalSecurityEvents", totalEvents);
        stats.put("blockedIPs", blockedCount);
        stats.put("monitoringActive", true);

        return stats;
    }
}
