package ro.fils.recruitment.events;

import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import ro.fils.recruitment.identity.ActorService;
import ro.fils.recruitment.shared.ApiException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final RestClient client;
  private final ActorService actors;

  public NotificationController(
    ActorService a,
    @Value("${app.notification-url}") String url,
    @Value("${app.internal-secret}") String secret
  ) {
    actors = a;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofSeconds(2));
    factory.setReadTimeout(Duration.ofSeconds(3));
    client = RestClient.builder()
      .baseUrl(url)
      .defaultHeader("X-Service-Key", secret)
      .requestFactory(factory)
      .build();
  }

  private Object get(String path) {
    Long id = actors.current().id;
    try {
      return client
        .get()
        .uri(path + "?recipientId=" + id)
        .retrieve()
        .body(Object.class);
    } catch (Exception e) {
      throw new ApiException(
        503,
        "INBOX_UNAVAILABLE",
        "Your inbox is temporarily unavailable. Please try again."
      );
    }
  }

  @GetMapping
  public Object list() {
    return get("/internal/notifications");
  }

  @GetMapping("/unread-count")
  public Object unread() {
    return get("/internal/notifications/unread-count");
  }

  @PostMapping("/{id}/read")
  public Object read(@PathVariable Long id) {
    Long recipient = actors.current().id;
    try {
      return client
        .post()
        .uri("/internal/notifications/" + id + "/read")
        .body(java.util.Map.of("recipientId", recipient))
        .retrieve()
        .body(Object.class);
    } catch (
      org.springframework.web.client.HttpClientErrorException.NotFound e
    ) {
      throw ApiException.missing();
    } catch (Exception e) {
      throw new ApiException(
        503,
        "INBOX_UNAVAILABLE",
        "Your inbox is temporarily unavailable. Please try again."
      );
    }
  }
}
