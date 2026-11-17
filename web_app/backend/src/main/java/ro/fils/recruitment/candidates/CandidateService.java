package ro.fils.recruitment.candidates;

import static ro.fils.recruitment.shared.Rules.*;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import ro.fils.recruitment.applications.*;
import ro.fils.recruitment.identity.*;
import ro.fils.recruitment.jobs.*;

@Service
public class CandidateService {

  private final IdentityService identity;
  private final CandidateProfileRepository profiles;
  private final CvDocumentRepository cvs;
  private final CvStorageService storage;
  private final JobApplicationRepository applications;
  private final JobPostingRepository jobs;
  private final Clock clock;

  public CandidateService(
    IdentityService i,
    CandidateProfileRepository p,
    CvDocumentRepository c,
    CvStorageService s,
    JobApplicationRepository a,
    JobPostingRepository j,
    Clock k
  ) {
    identity = i;
    profiles = p;
    cvs = c;
    storage = s;
    applications = a;
    jobs = j;
    clock = k;
  }

  public Map<String, Object> cvDto(CvDocument c) {
    return map(
      "id",
      c.id,
      "originalName",
      c.originalName,
      "sizeBytes",
      c.sizeBytes,
      "uploadedAt",
      c.uploadedAt
    );
  }

  public Object profile() {
    var p = identity.candidate();
    return map(
      "summary",
      p.summary,
      "skills",
      p.skills,
      "education",
      p.education,
      "experience",
      p.experience,
      "complete",
      p.isComplete(),
      "currentCv",
      p.currentCvId == null ? null : cvDto(found(cvs.findById(p.currentCvId)))
    );
  }

  @Transactional
  public Object updateProfile(Map<String, Object> in) {
    var p = identity.candidate();
    p.summary = text(in, "summary", 5000, false);
    p.skills = text(in, "skills", 3000, false);
    p.education = text(in, "education", 10000, false);
    p.experience = text(in, "experience", 10000, false);
    profiles.saveAndFlush(p);
    return profile();
  }

  @Transactional
  public Object uploadCv(MultipartFile file) {
    var p = identity.candidate();
    String key = storage.storeValidatedPdf(file);
    TransactionSynchronizationManager.registerSynchronization(
      new TransactionSynchronization() {
        @Override
        public void afterCompletion(int status) {
          if (status != STATUS_COMMITTED) storage.removeNew(key);
        }
      }
    );
    var c = new CvDocument();
    c.candidateId = p.id;
    c.storageKey = key;
    c.originalName = PathName.clean(file.getOriginalFilename());
    c.sizeBytes = file.getSize();
    c.uploadedAt = clock.instant();
    cvs.saveAndFlush(c);
    p.currentCvId = c.id;
    profiles.save(p);
    return cvDto(c);
  }

  public CvDocument authorizeCv(Long id) {
    var c = found(cvs.findById(id));
    var u = identity.currentUser();
    if ("CANDIDATE".equals(u.role)) {
      require(
        identity.candidate().id.equals(c.candidateId),
        403,
        "FORBIDDEN",
        "This CV is private"
      );
    } else {
      Long company = identity.attached().companyId;
      boolean allowed = applications
        .findAll()
        .stream()
        .anyMatch(
          a ->
            a.submittedCvId.equals(c.id) &&
            found(jobs.findById(a.jobId)).companyId.equals(company)
        );
      require(
        allowed,
        403,
        "FORBIDDEN",
        "This CV was not submitted to your company"
      );
    }
    return c;
  }

  public java.nio.file.Path downloadCv(Long id) {
    return storage.load(authorizeCv(id).storageKey);
  }

  static class PathName {

    static String clean(String s) {
      String n = s.replace('\\', '/');
      n = n.substring(n.lastIndexOf('/') + 1);
      return n
        .substring(0, Math.min(n.length(), 255))
        .replaceAll("[\\r\\n]", "");
    }
  }
}
