package ro.fils.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/notifications")
public class InboxController {

  public record Recipient(@NotNull @Positive Long recipientId) {}

  private final InboxRepository inbox;
  private final InboxService service;

  public InboxController(InboxRepository i, InboxService s) {
    inbox = i;
    service = s;
  }

  @GetMapping
  public Object list(@RequestParam Long recipientId) {
    return inbox.findByRecipientIdOrderByOccurredAtDescIdDesc(recipientId);
  }

  @GetMapping("/unread-count")
  public Object count(@RequestParam Long recipientId) {
    return Map.of(
      "count",
      inbox.countByRecipientIdAndReadAtIsNull(recipientId)
    );
  }

  @PostMapping("/{id}/read")
  public Object read(@PathVariable Long id, @Valid @RequestBody Recipient r) {
    return service.read(id, r.recipientId());
  }
}
