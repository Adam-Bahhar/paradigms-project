package ro.fils.recruitment.identity;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ro.fils.recruitment.model.UserAccount;
import ro.fils.recruitment.repository.UserAccountRepository;
import ro.fils.recruitment.shared.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  public record Register(
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(min = 10, max = 72) String password,
    @Pattern(regexp = "CANDIDATE|RECRUITER") @NotNull String role
  ) {}

  public record Login(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(max = 72) String password
  ) {}

  private record Attempts(int count, Instant until) {}

  private final Map<String, Attempts> failures = new ConcurrentHashMap<>();
  private final UserAccountRepository users;
  private final PasswordEncoder passwords;
  private final ActorService actors;
  private final Clock clock;

  public AuthController(
    UserAccountRepository u,
    PasswordEncoder p,
    ActorService a,
    Clock c
  ) {
    users = u;
    passwords = p;
    actors = a;
    clock = c;
  }

  public static Map<String, Object> view(UserAccount u) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("id", u.id);
    m.put("name", u.name);
    m.put("email", u.email);
    m.put("role", u.role);
    m.put("companyId", u.companyId);
    return m;
  }

  @GetMapping("/csrf")
  public Map<String, String> csrf(CsrfToken token) {
    return Map.of(
      "token",
      token.getToken(),
      "headerName",
      token.getHeaderName()
    );
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public Map<String, Object> register(@Valid @RequestBody Register d) {
    String email = d.email().strip().toLowerCase(Locale.ROOT);
    if (users.findByEmail(email).isPresent()) throw ApiException.conflict(
      "An account with this email already exists."
    );
    if (
      d.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
    ) throw ApiException.bad("Password must fit within 72 UTF-8 bytes.");
    var u = new UserAccount();
    u.name = d.name().strip();
    u.email = email;
    u.passwordHash = passwords.encode(d.password());
    u.role = d.role();
    users.saveAndFlush(u);
    return view(u);
  }

  @PostMapping("/login")
  public Map<String, Object> login(
    @Valid @RequestBody Login d,
    HttpServletRequest request,
    HttpServletResponse response
  ) {
    String email = d.email().strip().toLowerCase(Locale.ROOT),
      key = request.getRemoteAddr() + ":" + email;
    Instant now = clock.instant();
    failures.entrySet().removeIf(x -> x.getValue().until().isBefore(now));
    var prior = failures.get(key);
    if (prior != null && prior.count() >= 10) throw new ApiException(
      429,
      "TOO_MANY_ATTEMPTS",
      "Too many attempts. Try again in 15 minutes."
    );
    var u = users.findByEmail(email).orElse(null);
    if (u == null || !passwords.matches(d.password(), u.passwordHash)) {
      if (failures.size() > 10000) failures.clear();
      failures.compute(key, (k, v) ->
        new Attempts(v == null ? 1 : v.count() + 1, now.plusSeconds(900))
      );
      throw new ApiException(
        401,
        "INVALID_CREDENTIALS",
        "Email or password is incorrect."
      );
    }
    failures.remove(key);
    request.getSession();
    request.changeSessionId();
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
      new UsernamePasswordAuthenticationToken(
        u.email,
        null,
        List.of(new SimpleGrantedAuthority("ROLE_" + u.role))
      )
    );
    SecurityContextHolder.setContext(context);
    new HttpSessionSecurityContextRepository().saveContext(
      context,
      request,
      response
    );
    return view(u);
  }

  @GetMapping("/me")
  public Map<String, Object> me() {
    return view(actors.current());
  }

  @PostMapping("/logout")
  public Map<String, String> logout(HttpServletRequest request) {
    var session = request.getSession(false);
    if (session != null) session.invalidate();
    SecurityContextHolder.clearContext();
    return Map.of("message", "Signed out.");
  }
}
