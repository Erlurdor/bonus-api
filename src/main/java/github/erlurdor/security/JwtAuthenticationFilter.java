package github.erlurdor.security;

import github.erlurdor.system.Constant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Фильтр для извлечения и валидации JWT Bearer токена из заголовка Authorization.
 * При успешной валидации устанавливает SecurityContext с ролями пользователя.
 * WRITE роль включает в себя READ — реализовано через выдачу обоих authority.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    JwtTokenProvider jwtTokenProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader != null && authHeader.startsWith(Constant.BEARER_PREFIX)) {
            String token = authHeader.substring(Constant.BEARER_PREFIX.length());

            if (jwtTokenProvider.validateToken(token)) {
                Role role = jwtTokenProvider.extractRole(token);
                List<SimpleGrantedAuthority> authorities = buildAuthorities(role);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(role.name(), null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    private List<SimpleGrantedAuthority> buildAuthorities(Role role) {
        return switch (role) {
            case WRITE -> List.of(
                    new SimpleGrantedAuthority("ROLE_WRITE"),
                    new SimpleGrantedAuthority("ROLE_READ")
            );
            case READ -> List.of(
                    new SimpleGrantedAuthority("ROLE_READ")
            );
        };
    }
}
