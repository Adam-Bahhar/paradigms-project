package ro.fils.recruitment.applications;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.fils.recruitment.identity.ActorService;
import ro.fils.recruitment.shared.Rules;

@RestController
@RequestMapping("/api")
public class ApplicationController {

  private final ApplicationService service;
  private final ActorService actors;

  public ApplicationController(ApplicationService s, ActorService a) {
    service = s;
    actors = a;
  }

  @PostMapping("/jobs/{jobId}/applications")
  @ResponseStatus(HttpStatus.CREATED)
  public Object submit(
    @PathVariable Long jobId,
    @Valid @RequestBody ApplicationService.Submit v
  ) {
    var u = actors.current();
    return service.view(u, service.submit(u, jobId, v), true);
  }

  @GetMapping("/applications/mine")
  public Object mine() {
    var u = actors.current();
    Rules.role(u, "CANDIDATE");
    return service
      .list(u)
      .stream()
      .map(a -> service.view(u, a, false))
      .toList();
  }

  @GetMapping("/company/applications")
  public Object company() {
    var u = actors.current();
    Rules.role(u, "RECRUITER");
    return service
      .list(u)
      .stream()
      .map(a -> service.view(u, a, false))
      .toList();
  }

  @GetMapping("/applications/{id}")
  public Object detail(@PathVariable Long id) {
    var u = actors.current();
    return service.view(u, service.get(id), true);
  }

  @PostMapping("/applications/{id}/status")
  public Object status(
    @PathVariable Long id,
    @Valid @RequestBody ApplicationService.Change v
  ) {
    var u = actors.current();
    Rules.role(u, "RECRUITER");
    return service.view(u, service.change(u, id, v), true);
  }

  @PostMapping("/applications/{id}/withdraw")
  public Object withdraw(
    @PathVariable Long id,
    @Valid @RequestBody ApplicationService.Change v
  ) {
    var u = actors.current();
    Rules.role(u, "CANDIDATE");
    return service.view(
      u,
      service.change(
        u,
        id,
        new ApplicationService.Change("WITHDRAWN", v.reason(), v.version())
      ),
      true
    );
  }
}
