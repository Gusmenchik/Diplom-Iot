package DiplomIot.controller;

import DiplomIot.dto.AuthRequest;
import DiplomIot.dto.RegisterRequest;
import DiplomIot.entity.RefreshToken;
import DiplomIot.entity.User;
import DiplomIot.repository.UserRepository;
import DiplomIot.security.BruteforceDetectionService;
import DiplomIot.security.JWTService;
import DiplomIot.security.RefreshTokenService;
import DiplomIot.service.AuditService;
import aj.org.objectweb.asm.ConstantDynamic;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired private UserRepository userRepository;
    @Autowired private JWTService jwtService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RefreshTokenService refreshTokenService;
    @Autowired private AuditService auditService;
    @Autowired private BruteforceDetectionService bruteforceDetectionService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // По умолчанию - роль USER
        user.addRole("USER");

        // Первый пользователь = ADMIN (для удобства тестирования)
        if (userRepository.count() == 0) {
            user.addRole("ADMIN");
            System.out.println("First user registered as ADMIN");
        }

        userRepository.save(user);

        // Аудит
        auditService.log("USER_REGISTER",
                "User registered with roles: " + user.getRoles(),
                "USER", user.getId(), true, request.getUsername());

        return ResponseEntity.ok("User registered successfully");
    }

    @PostMapping("/assign-role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> assignRole(@RequestBody Map<String, String> request, Authentication authentication) {
        String username = request.get("username");
        String role = request.get("role");

        if (!Arrays.asList("USER", "ADMIN").contains(role)) {
            return ResponseEntity.badRequest().body("Invalid role. Allowed: USER, ADMIN");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.addRole(role);
        userRepository.save(user);

        auditService.log("ROLE_ASSIGNED",
                "Role " + role + " assigned to user " + username,
                "USER", user.getId(), true, authentication.getName());

        return ResponseEntity.ok("Role assigned successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request, HttpServletRequest httpRequest) {

        // Проверяем не заблокирован ли IP
        String clientIp = httpRequest.getRemoteAddr();
        if (bruteforceDetectionService.isIpBlocked(clientIp)) {
            return ResponseEntity.status(429)
                    .body("IP temporarily blocked due to too many failed attempts. Try again in 15 minutes.");
        }

        User user = userRepository.findByUsername(request.getUsername()).orElse(null);
        boolean loginSuccess = user != null && passwordEncoder.matches(request.getPassword(), user.getPassword());

        // Логируем попытку входа
        auditService.logLogin(request.getUsername(), loginSuccess);

        if (!loginSuccess) {
            // Регистрируем неудачную попытку
            bruteforceDetectionService.recordFailedLogin(request.getUsername(), httpRequest);
            return ResponseEntity.status(401).body("Invalid credentials");
        }

        // Сбрасываем счетчик неудачных попыток при успешном входе
        bruteforceDetectionService.recordSuccessfulLogin(request.getUsername(), httpRequest);

        String accessToken = jwtService.generateAccessToken(user.getUsername());
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getUsername());

        Map<String, String> response = new HashMap<>();
        response.put("accessToken", accessToken);
        response.put("refreshToken", refreshToken.getToken());
        response.put("username", user.getUsername());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");

        if (refreshToken == null) {
            return ResponseEntity.badRequest().body("Refresh token is required");
        }

        Optional<RefreshToken> storedToken = refreshTokenService.findByToken(refreshToken);

        if (storedToken.isEmpty() || !refreshTokenService.verifyToken(storedToken.get())) {
            return ResponseEntity.status(401).body("Invalid or expired refresh token");
        }

        // Создаем новый access токен
        String username = storedToken.get().getUsername();
        String newAccessToken = jwtService.generateAccessToken(username);

        Map<String, String> response = new HashMap<>();
        response.put("accessToken", newAccessToken);
        response.put("tokenType", "Bearer");
        response.put("expiresIn", "900");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        String username = null;

        if (refreshToken != null) {
            // Получаем username из токена перед отзывом
            try {
                username = jwtService.extractUsername(refreshToken);
            } catch (Exception e) {
                // ignore
            }
            refreshTokenService.revokeToken(refreshToken);
        }

        // Логируем выход
        if (username != null) {
            auditService.logLogout(username);
        }

        return ResponseEntity.ok("Logged out successfully");
    }

    @PostMapping("/logout-all")
    public ResponseEntity<?> logoutAll(@RequestBody Map<String, String> request) {
        String username = request.get("username");

        if (username != null) {
            refreshTokenService.revokeAllUserTokens(username);
            return ResponseEntity.ok("All sessions revoked for user: " + username);
        }

        return ResponseEntity.badRequest().body("Username is required");
    }
}