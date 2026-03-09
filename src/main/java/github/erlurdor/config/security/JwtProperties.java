package github.erlurdor.config.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Настройки JWT: секрет, время жизни, маппинг API-ключей на роли
 */
@Data
@ConfigurationProperties(prefix = "app.security.jwt")
public class JwtProperties {
    String secret;
    long expirationMs;
    Map<String, String> apiKeys;
}
