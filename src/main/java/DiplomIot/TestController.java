package DiplomIot;

import DiplomIot.entity.User;
import DiplomIot.repository.UserRepository;
import DiplomIot.security.BruteforceDetectionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import DiplomIot.security.JWTService;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/test")
public class TestController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JWTService jwtService;


    @GetMapping("/db-test")
    public Map<String, String> dbTest() {
        Map<String, String> result = new HashMap<>();

        // 1. Считаем пользователей
        long count = userRepository.count();
        result.put("users_before", String.valueOf(count));

        // 2. Создаем тестового пользователя
        if (count == 0) {
            User user = new User();
            user.setUsername("test");
            user.setEmail("test@mail.com");
            user.setPassword("123");
            user.getRoles().add("USER");

            userRepository.save(user);
            result.put("action", "user_created");
        }

        // 3. Снова считаем
        result.put("users_after", String.valueOf(userRepository.count()));

        // 4. Показываем всех
        userRepository.findAll().forEach(u -> {
            result.put("user_" + u.getId(), u.getUsername() + " - " + u.getEmail());
        });

        return result;
    }

    @GetMapping("/rate-test")
    public String rateTest() {
        return "Rate limit test - " + LocalDateTime.now();
    }

    @GetMapping("/debug-auth")
    public Map<String, Object> debugAuth(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();

        String authHeader = request.getHeader("Authorization");
        result.put("hasAuthHeader", authHeader != null);

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                result.put("tokenType", jwtService.extractTokenType(token));
                result.put("isAccessValid", jwtService.validateAccessToken(token));
                result.put("isRefreshValid", jwtService.validateRefreshToken(token));
                result.put("username", jwtService.extractUsername(token));
            } catch (Exception e) {
                result.put("error", e.getMessage());
            }
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        result.put("isAuthenticated", auth != null && auth.isAuthenticated());
        result.put("principal", auth != null ? auth.getPrincipal() : null);

        return result;
    }

    @GetMapping("/test-encryption")
    public Map<String, String> testEncryption() {
        Map<String, String> result = new HashMap<>();

        // Создаем тестового пользователя
        User testUser = new User();
        testUser.setUsername("encrypt_test");
        testUser.setEmail("secret@email.com");
        testUser.setPassword("test");
        testUser.getRoles().add("USER");

        userRepository.save(testUser);

        // Получаем из БД
        User fromDb = userRepository.findByUsername("encrypt_test").orElse(null);

        if (fromDb != null) {
            result.put("original_email", "secret@email.com");
            result.put("stored_email_raw", fromDb.getEmail()); // Должно начинаться с ENC:
            result.put("is_encrypted", String.valueOf(fromDb.getEmail().startsWith("ENC:")));
            result.put("decrypted_email", fromDb.getEmail()); // Автоматически расшифруется
        }

        return result;
    }

}
