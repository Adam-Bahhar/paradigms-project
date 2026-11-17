package ro.fils.recruitment.jobs;

import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class JobController {

  private final JobService service;

  public JobController(JobService s) {
    service = s;
  }

  @GetMapping("/jobs")
  Object search(
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String location,
    @RequestParam(required = false) String employmentType,
    @RequestParam(defaultValue = "NEWEST") String sort
  ) {
    return service.search(keyword, location, employmentType, sort);
  }

  @GetMapping("/jobs/{id}")
  Object get(@PathVariable Long id) {
    return service.detail(id);
  }

  @GetMapping("/company/jobs")
  Object own(@RequestParam(required = false) String status) {
    return service.own(status);
  }

  @PostMapping("/jobs")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  Object create(@RequestBody Map<String, Object> in) {
    return service.createDraft(in);
  }

  @PutMapping("/jobs/{id}")
  Object update(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.update(id, in);
  }

  @PostMapping("/jobs/{id}/publish")
  Object publish(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.publish(id, in);
  }

  @PostMapping("/jobs/{id}/close")
  @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
  void close(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    service.close(id, in);
  }
}
