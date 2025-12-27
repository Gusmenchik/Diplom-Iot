package DiplomIot.controller;

import DiplomIot.security.JWTService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminPanelController {

    @Autowired
    private JWTService jwtService;

    @GetMapping("/admin-panel")
    public String adminPanel(Model model, HttpServletRequest request) {
        // Проверяем аутентификацию
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            // Перенаправляем на логин если не аутентифицирован
            return "redirect:/auth/login-page";
        }

        // Проверяем роль ADMIN
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
            // 403 - нет прав
            model.addAttribute("error", "Access denied. ADMIN role required.");
            return "error"; // создай templates/error.html
        }

        // Добавляем токен в модель для JavaScript
        String token = extractTokenFromRequest(request);
        model.addAttribute("token", token);

        return "admin-panel";
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        // 1. Проверяем Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        // 2. Проверяем cookies
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("token".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        // 3. Проверяем параметр запроса
        String tokenParam = request.getParameter("token");
        if (tokenParam != null) {
            return tokenParam;
        }

        return "";
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/admin-panel";
    }
}