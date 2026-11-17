package ro.fils.recruitment.candidates;

import java.util.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class CandidateController {

  private final CandidateService service;

  public CandidateController(CandidateService s) {
    service = s;
  }

  @GetMapping("/candidate/profile")
  Object profile() {
    return service.profile();
  }

  @PutMapping("/candidate/profile")
  Object update(@RequestBody Map<String, Object> in) {
    return service.updateProfile(in);
  }

  @PostMapping("/candidate/cv")
  @ResponseStatus(HttpStatus.CREATED)
  Object upload(@RequestPart("file") MultipartFile file) {
    return service.uploadCv(file);
  }

  @GetMapping("/cv/{id}/download")
  ResponseEntity<?> download(@PathVariable Long id) {
    var cv = service.authorizeCv(id);
    return ResponseEntity.ok()
      .contentType(MediaType.APPLICATION_PDF)
      .header("X-Content-Type-Options", "nosniff")
      .header(
        HttpHeaders.CONTENT_DISPOSITION,
        ContentDisposition.attachment()
          .filename(cv.originalName, java.nio.charset.StandardCharsets.UTF_8)
          .build()
          .toString()
      )
      .body(new FileSystemResource(service.downloadCv(id)));
  }
}
