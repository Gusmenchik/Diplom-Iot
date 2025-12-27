package DiplomIot.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final int LIMIT = 50; // запросов в минуту
    private final Duration DURATION = Duration.ofMinutes(1);

    public boolean allowRequest(HttpServletRequest request) {
        String ip = getClientIp(request);
        Bucket bucket = buckets.computeIfAbsent(ip, this::createBucket);
        return bucket.tryConsume(1);
    }

    private Bucket createBucket(String ip) {
        Bandwidth limit = Bandwidth.classic(LIMIT, Refill.intervally(LIMIT, DURATION));
        return Bucket.builder().addLimit(limit).build();
    }

    private String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null) {
            return xfHeader.split(",")[0];
        }
        return request.getRemoteAddr();
    }
}
