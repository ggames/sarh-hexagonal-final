package com.fich.sarh.auth.infrastructure.adapter.configuration.security.filter;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.fich.sarh.auth.infrastructure.adapter.configuration.security.CustomUserDetails;
import com.fich.sarh.auth.infrastructure.adapter.configuration.security.jwt.JwtUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
public class JwtTokenValidator extends OncePerRequestFilter {

    Logger logger = LoggerFactory.getLogger(this.getClass());

    private final JwtUtils jwtUtils;

    private static final Set<String> ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED = Set.of(
            "/auth/change",
            "/auth/logout",
            "/auth/csrf"
    );

    public JwtTokenValidator(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }


    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        return path.equals("/auth/log-in") || path.equals("/auth/refresh");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Rutas públicas de autenticación: pasar directo sin verificar token
        if (path.equals("/auth/log-in") || path.equals("/auth/refresh")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        // Si no hay token, pasar a la cadena — Spring Security decidirá si el endpoint requiere auth
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.debug("No Authorization header para URI: {}", path);
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        // Si el token no es válido, pasar sin autenticar — Spring Security devolverá 401
        if (!jwtUtils.isTokenValid(token)) {
            logger.warn("Token no válido o expirado para URI: {}", path);
            filterChain.doFilter(request, response);
            return;
        }

        try {
            DecodedJWT decodedJWT = jwtUtils.validateToken(token);
            CustomUserDetails userDetails = jwtUtils.buildUserDetails(decodedJWT);

            if (!userDetails.isEnabled()
                    || !userDetails.isAccountNonLocked()
                    || !userDetails.isAccountNonExpired()
                    || !userDetails.isCredentialsNonExpired()) {
                SecurityContextHolder.clearContext();
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Cuenta no válida");
                return;
            }

            if (userDetails.getMustChangePassword() && !isAllowedWhenPasswordChangeRequired(request)) {
                SecurityContextHolder.clearContext();
                writeError(response, HttpServletResponse.SC_FORBIDDEN, "Cambio de contraseña requerido");
                return;
            }

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            SecurityContextHolder.getContext().setAuthentication(auth);
            logger.debug("Usuario autenticado desde JWT: {}", userDetails.getUsername());

        } catch (Exception e) {
            logger.error("Error al procesar el token JWT: {}", e.getMessage());
            // No se establece autenticación; Spring Security manejará la respuesta
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAllowedWhenPasswordChangeRequired(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        return ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED.contains(servletPath)
                || ALLOWED_WHEN_PASSWORD_CHANGE_REQUIRED.stream().anyMatch(servletPath::endsWith);
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
/*
   protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {


        String path = request.getRequestURI();

        if (path.startsWith("/auth/")) {
            DatabaseContextHolder.setDatabaseType(DatabaseType.AUTH);
            logger.info(">>> USING AUTH DATABASE FOR {}", path);
        } else {
            DatabaseContextHolder.setDatabaseType(DatabaseType.PROD);
            logger.info(">>> USING PROD DATABASE FOR {}", path);
        }

        try {
            logger.error(">>> JWT FILTER EJECUTADO PARA {}", request.getRequestURI());

            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            String token = authHeader.substring(7);

            if (!jwtUtils.isTokenValid(token)) {
                logger.warn("Token no válido o expirado para URI: {}", request.getRequestURI());
                // No se establece la autenticación, el SecurityConfig lo manejará.
                filterChain.doFilter(request, response);
                return;
            }

            try {

                // 3. Decodificar el JWT y construir CustomUserDetails
                DecodedJWT decodedJWT = jwtUtils.validateToken(token);

                // 4. Construir CustomUserDetails y el objeto Authentication
                CustomUserDetails userDetails = jwtUtils.buildUserDetails(decodedJWT);

                // El token de acceso solo debería llegar a rutas que requieren autenticación,
                // pero si la validación JWT es exitosa, se considera auténtico.
                Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails,
                        null,
                        userDetails.getAuthorities());

                // 5. Establecer la autenticación en el SecurityContext
                SecurityContextHolder.getContext().setAuthentication(authentication);

                logger.debug("Usuario autenticado: {}", userDetails.getUsername());

            } catch (JWTVerificationException e) {
                // Esto es redundante si se usa isTokenValid, pero se mantiene para robustez.
                logger.warn("Error al validar el token (aunque isTokenValid pasó): {}", e.getMessage());
                // No se establece la autenticación, se permite seguir a la cadena.
            }


        } finally {

            filterChain.doFilter(request, response);

            // limpiar contexto (MUY IMPORTANTE)
            DatabaseContextHolder.clear();
        }



    }
 */