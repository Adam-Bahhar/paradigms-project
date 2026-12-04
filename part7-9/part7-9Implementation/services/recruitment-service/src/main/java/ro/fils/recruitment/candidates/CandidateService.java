package ro.fils.recruitment.candidates;

import jakarta.validation.constraints.*;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.*;

@Service
public class CandidateService {

  public record Profile(
    @NotBlank @Size(max = 120) String name,
    @Size(max = 16000) String summary,
    @Size(max = 16000) String skills,
    @Size(max = 16000) String education,
    @Size(max = 16000) String experience,
    long version
  ) {}

  private final UserAccountRepository users;
  private final CvDocumentRepository cvs;
  private final JobApplicationRepository applications;
  private final JobPostingRepository jobs;
  private final Clock clock;
  private final Path directory;

  public CandidateService(
    UserAccountRepository u,
    CvDocumentRepository c,
    JobApplicationRepository a,
    JobPostingRepository j,
    Clock k,
    @Value("${app.cv-directory}") String d
  ) {
    users = u;
    cvs = c;
    applications = a;
    jobs = j;
    clock = k;
    directory = Path.of(d).toAbsolutePath().normalize();
  }

  public Map<String, Object> view(UserAccount u) {
    Rules.role(u, "CANDIDATE");
    var m = new LinkedHashMap<String, Object>();
    m.put("id", u.id);
    m.put("version", u.version);
    m.put("name", u.name);
    m.put("summary", u.summary);
    m.put("skills", u.skills);
    m.put("education", u.education);
    m.put("experience", u.experience);
    m.put(
      "cv",
      u.cvId == null
        ? null
        : cvView(cvs.findById(u.cvId).orElseThrow(ApiException::missing))
    );
    return m;
  }

  public Map<String, Object> cvView(CvDocument d) {
    return Map.of(
      "id",
      d.id,
      "name",
      d.originalName,
      "size",
      d.byteSize,
      "uploadedAt",
      d.uploadedAt
    );
  }

  @Transactional
  public Map<String, Object> update(UserAccount actor, Profile v) {
    Rules.role(actor, "CANDIDATE");
    var u = users.lockById(actor.id).orElseThrow(ApiException::missing);
    Rules.version(u, v.version());
    u.name = v.name().strip();
    u.summary = v.summary();
    u.skills = v.skills();
    u.education = v.education();
    u.experience = v.experience();
    users.saveAndFlush(u);
    return view(u);
  }

  @Transactional
  public Map<String, Object> upload(UserAccount actor, MultipartFile file)
    throws IOException {
    Rules.role(actor, "CANDIDATE");
    if (file.isEmpty()) throw ApiException.bad("Choose a PDF file.");
    if (file.getSize() > 5 * 1024 * 1024) throw new ApiException(
      413,
      "FILE_TOO_LARGE",
      "Choose a PDF no larger than 5 MiB."
    );
    String original = Optional.ofNullable(file.getOriginalFilename())
      .orElse("cv.pdf")
      .replace('\\', '/');
    original = original
      .substring(original.lastIndexOf('/') + 1)
      .replaceAll("[\\p{Cntrl}]", "");
    if (original.length() > 200) original = original.substring(
      original.length() - 200
    );
    if (
      !original.toLowerCase(Locale.ROOT).endsWith(".pdf") ||
      !"application/pdf".equalsIgnoreCase(file.getContentType())
    ) throw new ApiException(
      415,
      "UNSUPPORTED_FILE",
      "Only PDF files are accepted."
    );
    byte[] bytes = file.getBytes();
    try (var pdf = Loader.loadPDF(bytes)) {
      if (
        pdf.isEncrypted() || pdf.getNumberOfPages() == 0
      ) throw new IOException();
    } catch (Exception e) {
      throw ApiException.bad("Choose a readable, unencrypted PDF document.");
    }
    Files.createDirectories(directory);
    String storage = UUID.randomUUID() + ".pdf";
    Path path = directory.resolve(storage);
    Files.write(path, bytes, StandardOpenOption.CREATE_NEW);
    TransactionSynchronizationManager.registerSynchronization(
      new TransactionSynchronization() {
        @Override
        public void afterCompletion(int status) {
          if (status != STATUS_COMMITTED) try {
            Files.deleteIfExists(path);
          } catch (IOException ignored) {}
        }
      }
    );
    var u = users.lockById(actor.id).orElseThrow(ApiException::missing);
    var cv = new CvDocument();
    cv.ownerId = u.id;
    cv.originalName = original;
    cv.storageName = storage;
    cv.byteSize = bytes.length;
    cv.sha256 = java.util.HexFormat.of().formatHex(digest(bytes));
    cv.uploadedAt = clock.instant();
    cvs.saveAndFlush(cv);
    u.cvId = cv.id;
    users.saveAndFlush(u);
    return Map.of("cv", cvView(cv), "profileVersion", u.version);
  }

  private byte[] digest(byte[] bytes) {
    try {
      return java.security.MessageDigest.getInstance("SHA-256").digest(bytes);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  public CvDocument authorizedCv(UserAccount actor, Long id) {
    var cv = cvs.findById(id).orElseThrow(ApiException::missing);
    if (cv.ownerId.equals(actor.id)) return cv;
    if ("RECRUITER".equals(actor.role) && actor.companyId != null) {
      boolean allowed = applications
        .findAll()
        .stream()
        .filter(a -> a.cvId.equals(id))
        .anyMatch(a ->
          jobs
            .findById(a.jobId)
            .map(j -> actor.companyId.equals(j.companyId))
            .orElse(false)
        );
      if (allowed) return cv;
    }
    throw ApiException.missing();
  }

  public Path path(CvDocument cv) {
    Path p = directory.resolve(cv.storageName).normalize();
    if (
      !p.startsWith(directory) || !Files.isRegularFile(p)
    ) throw ApiException.missing();
    return p;
  }
}
