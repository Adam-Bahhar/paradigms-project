package ro.fils.recruitment.company;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.fils.recruitment.identity.ActorService;
import ro.fils.recruitment.shared.*;

@RestController
@RequestMapping("/api")
public class CompanyController {

  public record Join(@NotBlank @Size(max = 100) String code) {}

  private final CompanyService service;
  private final ActorService actors;

  public CompanyController(CompanyService s, ActorService a) {
    service = s;
    actors = a;
  }

  @GetMapping("/companies/{id}")
  public Object get(@PathVariable Long id) {
    return service.view(service.get(id));
  }

  @GetMapping("/company")
  public Object mine() {
    var a = actors.current();
    Rules.role(a, "RECRUITER");
    if (a.companyId == null) throw ApiException.missing();
    return service.view(service.get(a.companyId));
  }

  @PostMapping("/companies")
  @ResponseStatus(HttpStatus.CREATED)
  public Object create(@Valid @RequestBody CompanyService.Values v) {
    return service.create(actors.current(), v);
  }

  @PostMapping("/companies/join")
  public Object join(@Valid @RequestBody Join v) {
    return service.join(actors.current(), v.code());
  }

  @PutMapping("/company")
  public Object update(@Valid @RequestBody CompanyService.Values v) {
    return service.update(actors.current(), v);
  }
}
