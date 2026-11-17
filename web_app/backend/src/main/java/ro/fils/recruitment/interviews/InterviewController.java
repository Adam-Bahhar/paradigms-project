package ro.fils.recruitment.interviews;

import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class InterviewController {

  private final InterviewService service;

  public InterviewController(InterviewService s) {
    service = s;
  }

  @PostMapping("/applications/{id}/interviews")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  Object create(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.schedule(id, in);
  }

  @GetMapping("/interviews/mine")
  Object list() {
    return service.listMine();
  }

  @GetMapping("/interviews/{id}")
  Object get(@PathVariable Long id) {
    return service.detail(id);
  }

  @PutMapping("/interviews/{id}")
  Object edit(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.reschedule(id, in);
  }

  @PostMapping("/interviews/{id}/cancel")
  Object cancel(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.action(id, in, "cancel");
  }

  @PostMapping("/interviews/{id}/complete")
  Object complete(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.action(id, in, "complete");
  }

  @PatchMapping("/interviews/{id}/feedback")
  Object feedback(@PathVariable Long id, @RequestBody Map<String, Object> in) {
    return service.action(id, in, "feedback");
  }
}
