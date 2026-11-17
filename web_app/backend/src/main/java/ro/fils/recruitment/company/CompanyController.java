package ro.fils.recruitment.company;

import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CompanyController {

  private final CompanyService service;

  public CompanyController(CompanyService s) {
    service = s;
  }

  @PostMapping("/companies")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  Object create(@RequestBody Map<String, Object> in) {
    return service.create(in);
  }

  @PostMapping("/companies/join")
  Object join(@RequestBody Map<String, Object> in) {
    return service.join(
      ro.fils.recruitment.shared.Rules.text(in, "code", 100, true)
    );
  }

  @GetMapping("/company")
  Object own() {
    return service.own();
  }

  @PutMapping("/company")
  Object update(@RequestBody Map<String, Object> in) {
    return service.update(in);
  }

  @GetMapping("/companies/{id}")
  Object get(@PathVariable Long id) {
    return service.dto(service.get(id));
  }
}
