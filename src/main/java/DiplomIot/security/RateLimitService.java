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
    private final int LIMIT = 10; // запросов в минуту
    private final Duration DURATION = Duration.ofSeconds(30);

    public boolean allowRequest(HttpServletRequest request) {
        String ip = getClientIp(request);
        System.out.println("=== RATE LIMIT CHECK ===");
        System.out.println("IP: " + ip);

        Bucket bucket = buckets.computeIfAbsent(ip, this::createBucket);
        boolean consumed = bucket.tryConsume(1);

        System.out.println("Available tokens: " + bucket.getAvailableTokens());
        System.out.println("Request allowed: " + consumed);
        System.out.println("=======================");

        return consumed;
    }

    private Bucket createBucket(String ip) {
        Bandwidth limit = Bandwidth.classic(LIMIT, Refill.intervally(LIMIT, DURATION));
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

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
}
