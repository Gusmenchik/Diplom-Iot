package DiplomIot.repository;

import DiplomIot.entity.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    List<SecurityEvent> findByIpAddressAndTimestampAfter(String ipAddress, LocalDateTime timestamp);

    @Query("SELECT COUNT(s) FROM SecurityEvent s WHERE s.ipAddress = :ip AND s.timestamp > :time AND s.eventType = 'MULTIPLE_FAILED_LOGINS'")
    long countFailedLoginsSince(@Param("ip") String ipAddress, @Param("time") LocalDateTime since);

    List<SecurityEvent> findByBlockedTrue();
}