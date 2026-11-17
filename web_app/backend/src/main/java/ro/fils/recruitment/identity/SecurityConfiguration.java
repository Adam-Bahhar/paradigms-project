package ro.fils.recruitment.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.*;

@Configuration
public class SecurityConfiguration {

  @Bean
  PasswordEncoder passwordEncoder() {
    return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService userDetailsService(UserRepository users) {
    return name -> {
      var u = users
        .findByEmail(name.trim().toLowerCase(java.util.Locale.ROOT))
        .orElseThrow(() ->
          new UsernameNotFoundException("Invalid credentials")
        );
      return org.springframework.security.core.userdetails.User.withUsername(
        u.email
      )
        .password(u.passwordHash)
        .roles(u.role)
        .build();
    };
  }

  @Bean
  SecurityFilterChain chain(
    HttpSecurity h,
    ObjectMapper json,
    IdentityService identity
  ) throws Exception {
    h.csrf(c ->
      c
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
    );
    h.authorizeHttpRequests(a ->
      a
        .requestMatchers(
          "/api/auth/csrf",
          "/api/auth/register",
          "/api/auth/login"
        )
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
    );
    h.exceptionHandling(e ->
      e
        .authenticationEntryPoint((q, r, x) -> {
          r.setStatus(401);
          r.setContentType("application/json");
          json.writeValue(
            r.getWriter(),
            java.util.Map.of(
              "code",
              "UNAUTHENTICATED",
              "message",
              "Please sign in"
            )
          );
        })
        .accessDeniedHandler((q, r, x) -> {
          r.setStatus(403);
          r.setContentType("application/json");
          json.writeValue(
            r.getWriter(),
            java.util.Map.of(
              "code",
              "FORBIDDEN",
              "message",
              "Permission or CSRF validation failed"
            )
          );
        })
    );
    h.formLogin(f ->
      f
        .loginProcessingUrl("/api/auth/login")
        .successHandler((q, r, a) -> {
          r.setContentType("application/json");
          json.writeValue(r.getWriter(), identity.dto(identity.currentUser()));
        })
        .failureHandler((q, r, e) -> {
          r.setStatus(401);
          r.setContentType("application/json");
          json.writeValue(
            r.getWriter(),
            java.util.Map.of(
              "code",
              "INVALID_CREDENTIALS",
              "message",
              "Email or password is incorrect"
            )
          );
        })
    );
    h.logout(l ->
      l
        .logoutUrl("/api/auth/logout")
        .logoutSuccessHandler((q, r, a) -> r.setStatus(204))
    );
    return h.build();
  }
}
