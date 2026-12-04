package ro.fils.recruitment.candidates;

import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ro.fils.recruitment.identity.ActorService;

@RestController
@RequestMapping("/api")
public class CandidateController {

  private final CandidateService service;
  private final ActorService actors;

  public CandidateController(CandidateService s, ActorService a) {
    service = s;
    actors = a;
  }

  @GetMapping("/candidate/profile")
  public Object profile() {
    return service.view(actors.current());
  }

  @PutMapping("/candidate/profile")
  public Object update(@Valid @RequestBody CandidateService.Profile p) {
    return service.update(actors.current(), p);
  }

  @PostMapping("/candidate/cv")
  @ResponseStatus(HttpStatus.CREATED)
  public Object upload(@RequestParam("file") MultipartFile file)
    throws java.io.IOException {
    return service.upload(actors.current(), file);
  }

  @GetMapping("/cv/{id}/download")
  public ResponseEntity<?> download(@PathVariable Long id) {
    var cv = service.authorizedCv(actors.current(), id);
    return ResponseEntity.ok()
      .contentType(MediaType.APPLICATION_PDF)
      .header(
        HttpHeaders.CONTENT_DISPOSITION,
        ContentDisposition.attachment()
          .filename(cv.originalName, java.nio.charset.StandardCharsets.UTF_8)
          .build()
          .toString()
      )
      .body(new FileSystemResource(service.path(cv)));
  }
}
