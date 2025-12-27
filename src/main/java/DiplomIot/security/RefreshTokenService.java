package DiplomIot.security;

import DiplomIot.entity.RefreshToken;
import DiplomIot.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Date;
import java.util.Optional;

@Service
public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private JWTService jwtService;

    @Transactional
    public RefreshToken createRefreshToken(String username) {
        // Отзываем все старые токены пользователя
        refreshTokenRepository.revokeAllUserTokens(username);

        // Создаем новый токен
        String token = jwtService.generateRefreshToken(username);
        Date expiryDate = new Date(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(token);
        refreshToken.setUsername(username);
        refreshToken.setExpiryDate(expiryDate);
        refreshToken.setRevoked(false);

        return refreshTokenRepository.save(refreshToken);
    }

    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    @Transactional
    public void revokeToken(String token) {
        refreshTokenRepository.findByToken(token).ifPresent(refreshToken -> {
            refreshToken.setRevoked(true);
            refreshTokenRepository.save(refreshToken);
        });
    }

    @Transactional
    public void revokeAllUserTokens(String username) {
        refreshTokenRepository.revokeAllUserTokens(username);
    }

    public boolean verifyToken(RefreshToken token) {
        return token != null &&
                !token.isRevoked() &&
                token.getExpiryDate().after(new Date()) &&
                jwtService.validateRefreshToken(token.getToken());
    }
}
