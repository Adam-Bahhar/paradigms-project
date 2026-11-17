package ro.fils.recruitment.identity;

import java.util.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final IdentityService identity;

  public AuthController(IdentityService i) {
    identity = i;
  }

  @GetMapping("/csrf")
  Map<String, String> csrf(CsrfToken token) {
    return Map.of(
      "token",
      token.getToken(),
      "headerName",
      token.getHeaderName()
    );
  }

  @PostMapping("/register")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  Map<String, Object> register(@RequestBody Map<String, Object> input) {
    return identity.register(input);
  }

  @GetMapping("/me")
  Map<String, Object> me() {
    return identity.dto(identity.currentUser());
  }

  @PatchMapping("/me")
  Map<String, Object> update(@RequestBody Map<String, Object> input) {
    return identity.update(input);
  }
}
