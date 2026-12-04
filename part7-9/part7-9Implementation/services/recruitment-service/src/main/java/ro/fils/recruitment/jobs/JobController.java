package ro.fils.recruitment.jobs;

import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.fils.recruitment.identity.ActorService;
import ro.fils.recruitment.repository.JobPostingRepository;
import ro.fils.recruitment.shared.*;

@RestController
@RequestMapping("/api")
public class JobController {

  public record Version(long version) {}

  private final JobService service;
  private final ActorService actors;
  private final JobPostingRepository jobs;

  public JobController(JobService s, ActorService a, JobPostingRepository j) {
    service = s;
    actors = a;
    jobs = j;
  }

  @GetMapping("/jobs")
  public Object search(
    @RequestParam(defaultValue = "") String keyword,
    @RequestParam(defaultValue = "") String location,
    @RequestParam(defaultValue = "") String employmentType,
    @RequestParam(defaultValue = "NEWEST") String sort
  ) {
    return service
      .search(keyword, location, employmentType, sort)
      .stream()
      .map(service::view)
      .toList();
  }

  @GetMapping("/jobs/{id}")
  public Object detail(@PathVariable Long id) {
    var j = service.get(id);
    if ("DRAFT".equals(j.status)) {
      var a = actors.current();
      Rules.company(a, j.companyId);
    }
    return service.view(j);
  }

  @GetMapping("/company/jobs")
  public Object mine() {
    var a = actors.current();
    Rules.role(a, "RECRUITER");
    return a.companyId == null
      ? List.of()
      : jobs.findByCompanyId(a.companyId).stream().map(service::view).toList();
  }

  @PostMapping("/jobs")
  @ResponseStatus(HttpStatus.CREATED)
  public Object create(@Valid @RequestBody JobService.Values v) {
    return service.view(service.createDraft(actors.current(), v));
  }

  @PutMapping("/jobs/{id}")
  public Object update(
    @PathVariable Long id,
    @Valid @RequestBody JobService.Values v
  ) {
    return service.view(service.update(actors.current(), id, v));
  }

  @PostMapping("/jobs/{id}/publish")
  public Object publish(@PathVariable Long id, @RequestBody Version v) {
    return service.view(
      service.action(actors.current(), id, v.version(), "publish")
    );
  }

  @PostMapping("/jobs/{id}/close")
  public Object close(@PathVariable Long id, @RequestBody Version v) {
    return service.view(
      service.action(actors.current(), id, v.version(), "close")
    );
  }
}
