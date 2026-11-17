package ro.fils.recruitment.identity;

import static ro.fils.recruitment.shared.Rules.*;

import java.util.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.company.*;

@Service
public class IdentityService {

  private final UserRepository users;
  private final CandidateProfileRepository candidates;
  private final RecruiterProfileRepository recruiters;
  private final PasswordEncoder passwords;

  public IdentityService(
    UserRepository u,
    CandidateProfileRepository c,
    RecruiterProfileRepository r,
    PasswordEncoder p
  ) {
    users = u;
    candidates = c;
    recruiters = r;
    passwords = p;
  }

  public User currentUser() {
    var a = SecurityContextHolder.getContext().getAuthentication();
    require(
      a != null && a.isAuthenticated() && !"anonymousUser".equals(a.getName()),
      401,
      "UNAUTHENTICATED",
      "Please sign in"
    );
    return found(users.findByEmail(a.getName()));
  }

  public User role(String role) {
    User u = currentUser();
    require(
      role.equals(u.role),
      403,
      "FORBIDDEN",
      "This action is not available for your role"
    );
    return u;
  }

  public CandidateProfile candidate() {
    return found(candidates.findByUserId(role("CANDIDATE").id));
  }

  public RecruiterProfile recruiter() {
    return found(recruiters.findByUserId(role("RECRUITER").id));
  }

  public RecruiterProfile attached() {
    var r = recruiter();
    require(
      r.companyId != null,
      403,
      "COMPANY_REQUIRED",
      "Create or join a company first"
    );
    return r;
  }

  public void company(Long companyId) {
    require(
      Objects.equals(attached().companyId, companyId),
      403,
      "FORBIDDEN",
      "This record belongs to another company"
    );
  }

  public Map<String, Object> dto(User u) {
    return map(
      "id",
      u.id,
      "name",
      u.name,
      "email",
      u.email,
      "role",
      u.role,
      "companyId",
      recruiters
        .findByUserId(u.id)
        .map(r -> r.companyId)
        .orElse(null)
    );
  }

  @Transactional
  public Map<String, Object> register(Map<String, Object> in) {
    String email = text(in, "email", 254, true).toLowerCase(Locale.ROOT);
    require(
      email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"),
      400,
      "INVALID_INPUT",
      "Enter a valid email"
    );
    String pass = (String) in.get("password");
    require(
      pass != null &&
        pass.length() >= 8 &&
        pass.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
      400,
      "INVALID_INPUT",
      "Password must contain at least 8 characters and at most 72 UTF-8 bytes"
    );
    String role = text(in, "role", 30, true);
    require(
      Set.of("CANDIDATE", "RECRUITER").contains(role),
      400,
      "INVALID_INPUT",
      "Choose candidate or recruiter"
    );
    require(
      users.findByEmail(email).isEmpty(),
      409,
      "EMAIL_EXISTS",
      "This email is already registered"
    );
    User u = new User();
    u.email = email;
    u.name = text(in, "name", 100, true);
    u.role = role;
    u.passwordHash = passwords.encode(pass);
    users.saveAndFlush(u);
    if (role.equals("CANDIDATE")) {
      var p = new CandidateProfile();
      p.userId = u.id;
      candidates.save(p);
    } else {
      var p = new RecruiterProfile();
      p.userId = u.id;
      recruiters.save(p);
    }
    return dto(u);
  }

  @Transactional
  public Map<String, Object> update(Map<String, Object> in) {
    User u = currentUser();
    u.name = text(in, "name", 100, true);
    users.save(u);
    return dto(u);
  }
}
