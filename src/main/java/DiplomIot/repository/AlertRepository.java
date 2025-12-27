package DiplomIot.repository;

import DiplomIot.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByResolvedFalseOrderByTimestampDesc();

    List<Alert> findByAlertType(Alert.AlertType alertType);

    List<Alert> findBySeverityAndResolvedFalse(Alert.AlertSeverity severity);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.timestamp >= :since AND a.resolved = false")
    long countUnresolvedSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.timestamp >= :since")
    long countByTimestampAfter(@Param("since") LocalDateTime since);

    List<Alert> findByDeviceIdAndResolvedFalse(Long deviceId);
}