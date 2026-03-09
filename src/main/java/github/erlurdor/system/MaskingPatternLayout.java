package github.erlurdor.system;

import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Кастомный Logback layout для маскирования чувствительных данных в логах.
 * Заменяет Bearer токены на "Bearer [MASKED]".
 */
public class MaskingPatternLayout extends PatternLayout {
    private static final Pattern BEARER_PATTERN =
            Pattern.compile("Bearer\\s+[A-Za-z0-9\\-._~+/]+=*");

    @Override
    public String doLayout(ILoggingEvent event) {
        String message = super.doLayout(event);
        return maskSensitiveData(message);
    }

    private String maskSensitiveData(String message) {
        Matcher matcher = BEARER_PATTERN.matcher(message);
        return matcher.replaceAll("Bearer [MASKED]");
    }
}
