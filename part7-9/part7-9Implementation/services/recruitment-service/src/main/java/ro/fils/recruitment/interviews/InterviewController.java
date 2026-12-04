package ro.fils.recruitment.interviews;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.fils.recruitment.identity.ActorService;

@RestController
@RequestMapping("/api")
public class InterviewController {

  private final InterviewService service;
  private final ActorService actors;

  public InterviewController(InterviewService s, ActorService a) {
    service = s;
    actors = a;
  }

  @GetMapping("/interviews")
  public Object list() {
    var u = actors.current();
    return service
      .list(u)
      .stream()
      .map(i -> service.view(u, i))
      .toList();
  }

  @GetMapping("/interviews/{id}")
  public Object detail(@PathVariable Long id) {
    return service.view(actors.current(), service.get(id));
  }

  @PostMapping("/applications/{id}/interviews")
  @ResponseStatus(HttpStatus.CREATED)
  public Object create(
    @PathVariable Long id,
    @Valid @RequestBody InterviewService.Values v
  ) {
    var u = actors.current();
    return service.view(u, service.create(u, id, v));
  }

  @PutMapping("/interviews/{id}")
  public Object update(
    @PathVariable Long id,
    @Valid @RequestBody InterviewService.Values v
  ) {
    var u = actors.current();
    return service.view(u, service.update(u, id, v));
  }

  @PostMapping("/interviews/{id}/actions")
  public Object action(
    @PathVariable Long id,
    @Valid @RequestBody InterviewService.Action v
  ) {
    var u = actors.current();
    return service.view(u, service.action(u, id, v));
  }
}
