package ro.fils.recruitment.identity;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import ro.fils.recruitment.model.UserAccount;
import ro.fils.recruitment.repository.UserAccountRepository;
import ro.fils.recruitment.shared.ApiException;

@Service
public class ActorService {

  private final UserAccountRepository users;

  public ActorService(UserAccountRepository users) {
    this.users = users;
  }

  public UserAccount current() {
    var a = SecurityContextHolder.getContext().getAuthentication();
    if (
      a == null || !a.isAuthenticated() || "anonymousUser".equals(a.getName())
    ) throw new ApiException(
      401,
      "UNAUTHENTICATED",
      "Please sign in to continue."
    );
    return users
      .findByEmail(a.getName())
      .orElseThrow(() ->
        new ApiException(401, "UNAUTHENTICATED", "Please sign in again.")
      );
  }

  public UserAccount optional() {
    try {
      return current();
    } catch (ApiException e) {
      if (e.status == 401) return null;
      throw e;
    }
  }
}
