package ro.fils.recruitment.identity;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.csrf.*;

@Configuration
public class SecurityConfig {

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    var csrf = new CookieCsrfTokenRepository();
    csrf.setCookieHttpOnly(false);
    csrf.setCookiePath("/");
    http
      .csrf(c ->
        c
          .csrfTokenRepository(csrf)
          .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers("/actuator/health", "/api/auth/**")
          .permitAll()
          .requestMatchers(
            org.springframework.http.HttpMethod.GET,
            "/api/jobs",
            "/api/jobs/*",
            "/api/companies/*"
          )
          .permitAll()
          .anyRequest()
          .authenticated()
      )
      .requestCache(c -> c.disable())
      .formLogin(c -> c.disable())
      .httpBasic(c -> c.disable())
      .logout(c -> c.disable())
      .exceptionHandling(e ->
        e
          .authenticationEntryPoint((req, res, x) ->
            json(res, 401, "Please sign in to continue.")
          )
          .accessDeniedHandler((req, res, x) ->
            json(
              res,
              403,
              "Permission denied or security token expired. Refresh and retry."
            )
          )
      )
      .headers(h ->
        h.contentSecurityPolicy(c ->
          c.policyDirectives("default-src 'none'; frame-ancestors 'none'")
        )
      );
    return http.build();
  }

  private void json(
    jakarta.servlet.http.HttpServletResponse res,
    int status,
    String message
  ) throws java.io.IOException {
    res.setStatus(status);
    res.setContentType("application/json");
    new com.fasterxml.jackson.databind.ObjectMapper().writeValue(
      res.getWriter(),
      java.util.Map.of(
        "code",
        status == 401 ? "UNAUTHENTICATED" : "FORBIDDEN",
        "message",
        message,
        "fieldErrors",
        java.util.Map.of()
      )
    );
  }
}
