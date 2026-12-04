package ro.fils.notification;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class InternalSecurity {

  @Bean
  SecurityFilterChain chain(
    HttpSecurity http,
    @Value("${app.internal-secret}") String secret
  ) throws Exception {
    if (secret.length() < 32) throw new IllegalStateException(
      "Internal secret must be at least 32 characters"
    );
    var filter = new OncePerRequestFilter() {
      protected void doFilterInternal(
        jakarta.servlet.http.HttpServletRequest req,
        jakarta.servlet.http.HttpServletResponse res,
        jakarta.servlet.FilterChain chain
      ) throws java.io.IOException, jakarta.servlet.ServletException {
        if (req.getRequestURI().startsWith("/internal/")) {
          String key = req.getHeader("X-Service-Key");
          if (
            key != null &&
            MessageDigest.isEqual(
              secret.getBytes(StandardCharsets.UTF_8),
              key.getBytes(StandardCharsets.UTF_8)
            )
          ) SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(
              "recruitment-service",
              null,
              List.of(new SimpleGrantedAuthority("INTERNAL"))
            )
          );
        }
        chain.doFilter(req, res);
      }
    };
    http
      .csrf(c -> c.disable())
      .sessionManagement(s ->
        s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
      )
      .requestCache(c -> c.disable())
      .authorizeHttpRequests(a ->
        a
          .requestMatchers("/actuator/health")
          .permitAll()
          .requestMatchers("/internal/**")
          .hasAuthority("INTERNAL")
          .anyRequest()
          .denyAll()
      )
      .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class)
      .exceptionHandling(e ->
        e.authenticationEntryPoint((req, res, x) -> {
          res.setStatus(401);
          res.setContentType("application/json");
          res.getWriter().write("{} ");
        })
      );
    return http.build();
  }
}
