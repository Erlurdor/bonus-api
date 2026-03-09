package github.erlurdor.security;

import github.erlurdor.config.security.JwtProperties;
import github.erlurdor.security.dto.AuthRequest;
import github.erlurdor.security.dto.AuthResponse;
import github.erlurdor.system.Constant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Контроллер аутентификации: выдача JWT токенов по API-ключу
 */
@RestController
@RequestMapping(Constant.Url.Bonus.AUTH)
@Tag(name = "Authentication", description = "API для получения Bearer токенов")

@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {
    JwtProperties jwtProperties;
    JwtTokenProvider jwtTokenProvider;

    @Operation(summary = "Получить Bearer токен", description = "Обмен API-ключа на JWT Bearer токен")
    @ApiResponse(responseCode = "200", description = "Токен успешно выдан")
    @ApiResponse(responseCode = "401", description = "Невалидный API-ключ")
    @PostMapping("/token")
    public ResponseEntity<AuthResponse> authenticate(@Valid @RequestBody AuthRequest request) {
        String roleName = jwtProperties.getApiKeys().get(request.apiKey());

        if (roleName == null) {
            // Ключ чувствительный, так что не логгируем его
            log.warn("Authentication attempt with invalid API key");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid API key");
        }

        Role role = Role.valueOf(roleName);
        String token = jwtTokenProvider.generateToken(role);

        log.info("Token issued for role: {}", role);
        return ResponseEntity.ok(new AuthResponse(token, role.name(), jwtProperties.getExpirationMs()));
    }
}
