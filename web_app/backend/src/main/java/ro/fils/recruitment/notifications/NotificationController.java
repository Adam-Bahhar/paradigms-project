package ro.fils.recruitment.notifications;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService service;

  public NotificationController(NotificationService s) {
    service = s;
  }

  @GetMapping
  Object list(@RequestParam(defaultValue = "false") boolean unreadOnly) {
    return service.listMine(unreadOnly);
  }

  @GetMapping("/unread-count")
  Object count() {
    return java.util.Map.of("count", service.unreadCount());
  }

  @PatchMapping("/{id}/read")
  @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
  void read(@PathVariable Long id) {
    service.markRead(id);
  }
}
