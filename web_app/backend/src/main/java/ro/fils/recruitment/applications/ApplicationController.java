package ro.fils.recruitment.applications;

import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApplicationController {

  private final ApplicationService service;

  public ApplicationController(ApplicationService s) {
    service = s;
  }

  @PostMapping("/jobs/{id}/applications")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  Object submit(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.submit(id, in);
  }

  @GetMapping("/applications/mine")
  Object mine(@RequestParam(required = false) String status) {
    return service.listMine(status);
  }

  @GetMapping("/company/applications")
  Object company(
    @RequestParam(required = false) Long jobId,
    @RequestParam(required = false) String status
  ) {
    return service.listCompanyApplicants(jobId, status);
  }

  @GetMapping("/applications/{id}")
  Object get(@PathVariable Long id) {
    return service.detail(id);
  }

  @PatchMapping("/applications/{id}/status")
  Object status(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.changeStatus(id, in);
  }

  @PostMapping("/applications/{id}/withdraw")
  Object withdraw(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.withdraw(id, in);
  }
}
