package DiplomIot.controller;

import DiplomIot.entity.Alert;
import DiplomIot.repository.AlertRepository;
import DiplomIot.service.AlertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/alerts")
@PreAuthorize("hasRole('ADMIN')")
public class AlertController {

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private AlertService alertService;

    @GetMapping("/unresolved")
    public List<Alert> getUnresolvedAlerts() {
        return alertRepository.findByResolvedFalseOrderByTimestampDesc();
    }

    @GetMapping("/stats")
    public Map<String, Object> getAlertStats() {
        return alertService.getAlertStats();
    }

    @PostMapping("/{alertId}/resolve")
    public String resolveAlert(@PathVariable Long alertId,
                               @RequestBody Map<String, String> request) {
        String resolvedBy = request.get("resolvedBy");
        alertService.resolveAlert(alertId, resolvedBy);
        return "Alert resolved";
    }
}
