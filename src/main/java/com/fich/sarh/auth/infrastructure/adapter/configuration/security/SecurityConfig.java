package com.fich.sarh.auth.infrastructure.adapter.configuration.security;

import com.fich.sarh.auth.infrastructure.adapter.configuration.security.filter.JwtTokenValidator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.function.Supplier;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {
    Logger logger = LoggerFactory.getLogger(this.getClass());


    private final JwtTokenValidator jwtTokenValidator;

    private static final RequestMatcher COOKIE_AUTHENTICATED_PATHS = new OrRequestMatcher(
            new AntPathRequestMatcher("/auth/refresh"),
            new AntPathRequestMatcher("/auth/logout")
    );

    @Value("${auth.refresh.cookie.secure:true}")
    private boolean secureCookie = true;

    @Value("${auth.refresh.cookie.same-site:Lax}")
    private String sameSite = "Lax";

    @Value("${sarh.cors.allowed-origins:http://localhost:5173,https://sarh-react-v18-main-git-main-geragames-projects.vercel.app}")
    private List<String> allowedOrigins = List.of(
            "http://localhost:5173",
            "https://sarh-react-v18-main-git-main-geragames-projects.vercel.app"
    );

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setSecure(secureCookie);
        repository.setCookieCustomizer(cookie -> cookie.sameSite(sameSite));
        repository.setCookiePath("/");
        return repository;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD"));
        configuration.setAllowCredentials(true);
        configuration.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, "X-XSRF-TOKEN"));
        configuration.setExposedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, "X-XSRF-TOKEN"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        logger.debug("AUTH EN FILTRO: {}",
                SecurityContextHolder.getContext().getAuthentication());

        return httpSecurity
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository())
                        // Handler "plain": /auth/csrf devuelve el token crudo, que es
                        // el mismo valor de la cookie. Así funcionan tanto el header
                        // X-XSRF-TOKEN del frontend como su fallback leyendo la cookie.
                        // No se usa el handler XOR porque esta API no renderiza HTML
                        // (no aplica la mitigación BREACH) y el frontend espera el
                        // token crudo.
                        .csrfTokenRequestHandler(new PlainCsrfTokenRequestHandler())
                        .requireCsrfProtectionMatcher(COOKIE_AUTHENTICATED_PATHS))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                                    "/auth/log-in",
                                    "/auth/refresh",
                                    "/auth/csrf",
                                    "/auth/logout",
                                    // Fotos de perfil: las sirve el resource handler de
                                    // WebConfig y las consume un <img>, que no puede
                                    // enviar el header Authorization. Son de solo lectura.
                                    "/uploads/**"
                            ).permitAll()
                            .anyRequest().authenticated();
                })

                .addFilterBefore(jwtTokenValidator, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder passwordEncoder, AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Igual al handler "plain" por defecto, pero fuerza la resolución del token
     * en cada respuesta. Así la cookie XSRF-TOKEN se escribe incluso en
     * respuestas que no leen el atributo (por ejemplo el login), y el fallback
     * del frontend que lee la cookie siempre tiene un valor válido.
     */
    private static final class PlainCsrfTokenRequestHandler extends CsrfTokenRequestAttributeHandler {
        @Override
        public void handle(HttpServletRequest request, HttpServletResponse response, Supplier<CsrfToken> csrfToken) {
            super.handle(request, response, csrfToken);
            csrfToken.get();
        }
    }

}
