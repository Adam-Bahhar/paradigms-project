package ro.fils.recruitment.shared;

import java.net.URI;
import java.util.*;
import ro.fils.recruitment.model.*;

public final class Rules {

  private Rules() {}

  public static void role(UserAccount u, String role) {
    if (!role.equals(u.role)) throw new ApiException(
      403,
      "FORBIDDEN",
      "This action is unavailable for your role."
    );
  }

  public static void company(UserAccount u, Long companyId) {
    role(u, "RECRUITER");
    if (
      u.companyId == null || !u.companyId.equals(companyId)
    ) throw ApiException.missing();
  }

  public static void version(BaseEntity entity, long expected) {
    if (entity.version != expected) throw ApiException.conflict(
      "This record changed. Reload before saving."
    );
  }

  public static boolean blank(String s) {
    return s == null || s.isBlank();
  }

  public static void url(String value) {
    if (blank(value)) return;
    try {
      URI u = URI.create(value);
      String scheme = u.getScheme();
      if (
        scheme == null ||
        !(
          scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")
        ) ||
        u.getHost() == null ||
        u.getUserInfo() != null
      ) throw new IllegalArgumentException();
    } catch (IllegalArgumentException e) {
      throw ApiException.bad("Use a complete http:// or https:// web address.");
    }
  }

  public static boolean terminal(String status) {
    return Set.of("HIRED", "REJECTED", "WITHDRAWN").contains(status);
  }

  public static void transition(String from, String to, boolean candidate) {
    if (terminal(from)) throw ApiException.conflict(
      "This application is already final."
    );
    if (candidate) {
      if (!"WITHDRAWN".equals(to)) throw new ApiException(
        403,
        "FORBIDDEN",
        "Candidates may only withdraw applications."
      );
      return;
    }
    var next = Map.of(
      "SUBMITTED",
      "SCREENING",
      "SCREENING",
      "INTERVIEW",
      "INTERVIEW",
      "OFFERED",
      "OFFERED",
      "HIRED"
    );
    if (
      !"REJECTED".equals(to) && !Objects.equals(next.get(from), to)
    ) throw ApiException.conflict(
      "Choose the next recruitment stage or reject the application."
    );
  }
}
