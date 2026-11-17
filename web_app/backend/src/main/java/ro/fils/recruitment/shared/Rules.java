package ro.fils.recruitment.shared;

import java.time.*;
import java.util.*;

public final class Rules {

  private Rules() {}

  public static class Failure extends RuntimeException {

    public final int status;
    public final String code;

    public Failure(int status, String code, String message) {
      super(message);
      this.status = status;
      this.code = code;
    }
  }

  public static void require(
    boolean ok,
    int status,
    String code,
    String message
  ) {
    if (!ok) throw new Failure(status, code, message);
  }

  public static String text(
    Map<String, Object> in,
    String key,
    int max,
    boolean required
  ) {
    Object value = in.get(key);
    require(
      value == null || value instanceof String,
      400,
      "INVALID_INPUT",
      key + " must be text"
    );
    String s = value == null ? null : ((String) value).trim();
    if (s != null && s.isEmpty()) s = null;
    require(!required || s != null, 400, "INVALID_INPUT", key + " is required");
    require(
      s == null || s.length() <= max,
      400,
      "INVALID_INPUT",
      key + " is too long"
    );
    return s;
  }

  public static long number(Map<String, Object> in, String key) {
    try {
      return Long.parseLong(String.valueOf(in.get(key)));
    } catch (Exception ex) {
      throw new Failure(400, "INVALID_INPUT", key + " must be an integer");
    }
  }

  public static Instant instant(Map<String, Object> in, String key) {
    try {
      String s = text(in, key, 100, false);
      return s == null ? null : Instant.parse(s);
    } catch (Failure e) {
      throw e;
    } catch (Exception e) {
      throw new Failure(400, "INVALID_INPUT", key + " must be a UTC timestamp");
    }
  }

  public static void version(long actual, Map<String, Object> in) {
    require(
      actual == number(in, "version"),
      409,
      "STALE_VERSION",
      "This record changed. Reload before editing."
    );
  }

  public static void url(String s, String name) {
    if (s == null) return;
    try {
      var u = java.net.URI.create(s);
      require(
        Set.of("http", "https").contains(u.getScheme()) && u.getHost() != null,
        400,
        "INVALID_INPUT",
        name + " must be an absolute HTTP(S) URL"
      );
    } catch (IllegalArgumentException e) {
      throw new Failure(400, "INVALID_INPUT", name + " is not a valid URL");
    }
  }

  public static Map<String, Object> map(Object... pairs) {
    Map<String, Object> m = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) m.put(
      (String) pairs[i],
      pairs[i + 1]
    );
    return m;
  }

  public static <T> T found(Optional<T> item) {
    return item.orElseThrow(() ->
      new Failure(404, "NOT_FOUND", "Record not found")
    );
  }
}
