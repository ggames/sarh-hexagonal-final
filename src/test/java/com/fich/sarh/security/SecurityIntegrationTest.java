package com.fich.sarh.security;

import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.entity.AgentEntity;
import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.repository.AgentRepository;
import com.fich.sarh.auth.infrastructure.adapter.configuration.security.CustomUserDetails;
import com.fich.sarh.auth.infrastructure.adapter.configuration.security.jwt.JwtUtils;
import com.fich.sarh.common.DocumentType;
import com.fich.sarh.organizationalunit.infrastructure.adapters.outbound.persistence.entity.OrganizationalUnitEntity;
import com.fich.sarh.organizationalunit.infrastructure.adapters.outbound.persistence.repository.OrganizationalUnitRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.servlet.http.Cookie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private AgentRepository agentRepository;

    @Autowired
    private OrganizationalUnitRepository organizationalUnitRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void protectedEndpointRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/position/allposition")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void corsPreflightFromAllowedOriginIsAccepted() throws Exception {
        mockMvc.perform(options("/position/allposition")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void refreshEndpointRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginFromHttpsOriginBehindTlsProxyIsNotRejectedByCors() throws Exception {
        // nginx termina TLS y reenvía X-Forwarded-Proto=https. Sin el filtro de
        // forwarded headers, Spring ve http y rechaza el Origin https con 403
        // "Invalid CORS request" por considerarlo cross-origin.
        mockMvc.perform(post("/auth/log-in")
                        .header("Origin", "https://77-216-150-207.sslip.io")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "77-216-150-207.sslip.io")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nobody\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void csrfTokenIsUsableWhenTheCookieIsKept() throws Exception {
        MvcResult csrfResponse = mockMvc.perform(get("/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("X-XSRF-TOKEN"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("XSRF-TOKEN=")))
                // En el perfil de test la cookie no es Secure (HTTP)
                .andExpect(header().string(HttpHeaders.SET_COOKIE, not(containsString("Secure"))))
                .andReturn();

        Cookie xsrfCookie = csrfResponse.getResponse().getCookie("XSRF-TOKEN");
        String csrfToken = csrfResponse.getResponse().getHeader("X-XSRF-TOKEN");

        assertThat(xsrfCookie).isNotNull();
        assertThat(csrfToken).isNotBlank();

        // Con la cookie y el header presentes el CSRF pasa y el error es de
        // negocio (401 por refresh token inválido), no un 403 de CSRF.
        mockMvc.perform(post("/auth/refresh")
                        .cookie(new Cookie("refreshToken", "invalid-refresh"), xsrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rawCsrfCookieValueIsAcceptedAsHeader() throws Exception {
        // axios (navegador, misma origen) sobreescribe X-XSRF-TOKEN con el valor
        // crudo de la cookie XSRF-TOKEN. Con el handler "plain" ese valor es
        // válido y no devuelve un 403 espurio.
        MvcResult csrfResponse = mockMvc.perform(get("/auth/csrf"))
                .andExpect(status().isNoContent())
                .andReturn();

        Cookie xsrfCookie = csrfResponse.getResponse().getCookie("XSRF-TOKEN");
        String csrfToken = csrfResponse.getResponse().getHeader("X-XSRF-TOKEN");
        assertThat(xsrfCookie).isNotNull();
        assertThat(csrfToken).isEqualTo(xsrfCookie.getValue());

        mockMvc.perform(post("/auth/refresh")
                        .cookie(new Cookie("refreshToken", "invalid-refresh"), xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profilePicturesAreReadableWithoutAuthentication() throws Exception {
        // El <img> del frontend no puede enviar el Bearer token, así que
        // /uploads/** debe quedar fuera de la autenticación. Un archivo
        // inexistente da 404 (recurso no encontrado), nunca 403 (seguridad).
        mockMvc.perform(get("/uploads/profile-pictures/no-existe.png"))
                .andExpect(status().isNotFound());
    }

    @Test
    void authenticatedRequestCanMapLazyRelationsWithoutOpenInView() throws Exception {
        new TransactionTemplate(transactionManager).execute(status -> {
            AgentEntity director = agentRepository.save(AgentEntity.builder()
                    .firstname("Ana")
                    .lastname("Pérez")
                    .documenttype(DocumentType.DNI)
                    .document("33333333C")
                    .build());
            organizationalUnitRepository.save(OrganizationalUnitEntity.builder()
                    .nameUnit("Dirección")
                    .director(director)
                    .build());
            return null;
        });

        CustomUserDetails user = new CustomUserDetails(
                1L, "admin", null,
                AuthorityUtils.createAuthorityList("ROLE_USER"),
                true, true, true, true, false);
        var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        String token = jwtUtils.createToken(authentication, false);

        mockMvc.perform(get("/organizational/all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].director.firstname").value("Ana"));
    }

    private String tokenWithRole(String username, String role) {
        return tokenWithState(username, role, true, true, true, true, false);
    }

    private String tokenWithState(
            String username,
            String role,
            boolean enabled,
            boolean accountNonLocked,
            boolean accountNonExpired,
            boolean credentialsNonExpired,
            boolean mustChangePassword) {
        CustomUserDetails user = new CustomUserDetails(
                1L, username, null,
                AuthorityUtils.createAuthorityList(role),
                enabled, accountNonLocked, accountNonExpired, credentialsNonExpired, mustChangePassword);
        var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        return jwtUtils.createToken(authentication, mustChangePassword);
    }

    @Test
    void adminEndpointDeniesRoleUserWithForbidden() throws Exception {
        String token = tokenWithRole("regularUser", "ROLE_USER");

        mockMvc.perform(post("/api/admin/user/999/reset-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpointAllowsRoleAdmin() throws Exception {
        String token = tokenWithRole("adminUser", "ROLE_ADMIN");

        mockMvc.perform(post("/api/admin/user/999/reset-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyConsultRoleCanReadUsersButCannotDeleteUsers() throws Exception {
        String token = tokenWithRole("consultUser", "ROLE_ONLY_CONSULT");

        mockMvc.perform(get("/user/all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/user/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenWithPendingPasswordChangeCannotAccessOtherEndpoints() throws Exception {
        String token = tokenWithState(
                "pendingUser", "ROLE_USER", true, true, true, true, true);

        mockMvc.perform(get("/user/all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenWithDisabledAccountIsRejected() throws Exception {
        String token = tokenWithState(
                "disabledUser", "ROLE_USER", false, true, true, true, false);

        mockMvc.perform(get("/user/all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
