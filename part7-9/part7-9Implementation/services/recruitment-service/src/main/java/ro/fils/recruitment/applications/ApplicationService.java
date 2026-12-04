package ro.fils.recruitment.applications;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.candidates.CandidateService;
import ro.fils.recruitment.events.EventService;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.*;

@Service
public class ApplicationService {

  public record Submit(@Size(max = 8000) String coverLetter) {}

  public record Change(
    @NotBlank
    @Pattern(regexp = "SCREENING|INTERVIEW|OFFERED|HIRED|REJECTED|WITHDRAWN")
    String status,
    @Size(max = 1000) String reason,
    long version
  ) {}

  private final JobApplicationRepository applications;
  private final JobPostingRepository jobs;
  private final UserAccountRepository users;
  private final CvDocumentRepository cvs;
  private final StatusHistoryRepository history;
  private final InterviewRepository interviews;
  private final EventService events;
  private final CandidateService profiles;
  private final ObjectMapper json;
  private final Clock clock;

  public ApplicationService(
    JobApplicationRepository a,
    JobPostingRepository j,
    UserAccountRepository u,
    CvDocumentRepository c,
    StatusHistoryRepository h,
    InterviewRepository i,
    EventService e,
    CandidateService p,
    ObjectMapper m,
    Clock k
  ) {
    applications = a;
    jobs = j;
    users = u;
    cvs = c;
    history = h;
    interviews = i;
    events = e;
    profiles = p;
    json = m;
    clock = k;
  }

  public JobApplication get(Long id) {
    return applications.findById(id).orElseThrow(ApiException::missing);
  }

  public void authorize(UserAccount actor, JobApplication a) {
    if ("CANDIDATE".equals(actor.role)) {
      if (!actor.id.equals(a.candidateId)) throw ApiException.missing();
    } else Rules.company(
      actor,
      jobs.findById(a.jobId).orElseThrow(ApiException::missing).companyId
    );
  }

  public void addHistory(
    JobApplication a,
    String from,
    UserAccount actor,
    String reason
  ) {
    var h = new StatusHistory();
    h.applicationId = a.id;
    h.fromStatus = from;
    h.toStatus = a.status;
    h.actorId = actor.id;
    h.occurredAt = clock.instant();
    h.reason = reason;
    history.save(h);
  }

  @Transactional
  public JobApplication submit(UserAccount actor, Long jobId, Submit v) {
    Rules.role(actor, "CANDIDATE");
    var j = jobs.lockById(jobId).orElseThrow(ApiException::missing);
    var u = users.lockById(actor.id).orElseThrow(ApiException::missing);
    boolean valid =
      u.cvId != null &&
      cvs
        .findById(u.cvId)
        .map(
          c ->
            c.ownerId.equals(u.id) &&
            java.nio.file.Files.isRegularFile(profiles.path(c))
        )
        .orElse(false);
    var first = new ProfileCompleteHandler();
    first
      .linkWith(new JobOpenHandler())
      .linkWith(new DuplicateApplicationHandler());
    first.handle(
      new ApplicationSubmissionContext(
        u,
        j,
        valid,
        applications.existsByCandidateIdAndJobId(u.id, j.id),
        clock.instant()
      )
    );
    var a = new JobApplication();
    a.candidateId = u.id;
    a.jobId = j.id;
    a.cvId = u.cvId;
    a.coverLetter = v.coverLetter();
    a.submittedAt = clock.instant();
    try {
      var snapshot = new LinkedHashMap<>(profiles.view(u));
      snapshot.remove("version");
      a.profileSnapshot = json.writeValueAsString(snapshot);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    applications.saveAndFlush(a);
    addHistory(a, null, u, null);
    events.record(
      "APPLICATION_SUBMITTED",
      "APPLICATION",
      a.id,
      a.version,
      users.findByCompanyId(j.companyId),
      "New application",
      u.name + " applied for " + j.title + ".",
      "APPLICATION",
      a.id
    );
    return a;
  }

  @Transactional
  public JobApplication change(UserAccount actor, Long id, Change v) {
    var a = applications.lockById(id).orElseThrow(ApiException::missing);
    authorize(actor, a);
    Rules.version(a, v.version());
    boolean candidate = "CANDIDATE".equals(actor.role);
    Rules.transition(a.status, v.status(), candidate);
    var linked = interviews.findByApplicationId(a.id);
    if (
      "OFFERED".equals(v.status()) &&
      linked.stream().anyMatch(i -> "SCHEDULED".equals(i.status))
    ) throw ApiException.conflict(
      "Complete or cancel scheduled interviews before offering the role."
    );
    String from = a.status;
    a.status = v.status();
    if (Rules.terminal(a.status)) for (var i : linked)
      if ("SCHEDULED".equals(i.status)) {
        i.status = "CANCELLED";
        interviews.save(i);
        events.record(
          "INTERVIEW_CANCELLED",
          "INTERVIEW",
          i.id,
          i.version + 1,
          List.of(users.findById(a.candidateId).orElseThrow()),
          "Interview cancelled",
          "The interview was cancelled because your application is now " +
            a.status.toLowerCase(Locale.ROOT) +
            ".",
          "INTERVIEW",
          i.id
        );
      }
    applications.saveAndFlush(a);
    addHistory(a, from, actor, v.reason());
    var j = jobs.findById(a.jobId).orElseThrow();
    events.record(
      "APPLICATION_STATUS_CHANGED",
      "APPLICATION",
      a.id,
      a.version,
      List.of(users.findById(a.candidateId).orElseThrow()),
      "Application updated",
      j.title +
        ": your application is now " +
        a.status.toLowerCase(Locale.ROOT) +
        ".",
      "APPLICATION",
      a.id
    );
    return a;
  }

  public List<JobApplication> list(UserAccount actor) {
    if ("CANDIDATE".equals(actor.role)) return applications.findByCandidateId(
      actor.id
    );
    Rules.role(actor, "RECRUITER");
    return actor.companyId == null
      ? List.of()
      : applications.findByJobIdIn(
          jobs
            .findByCompanyId(actor.companyId)
            .stream()
            .map(j -> j.id)
            .toList()
        );
  }

  public Map<String, Object> view(
    UserAccount actor,
    JobApplication a,
    boolean detail
  ) {
    authorize(actor, a);
    var j = jobs.findById(a.jobId).orElseThrow();
    var m = new LinkedHashMap<String, Object>();
    m.put("id", a.id);
    m.put("version", a.version);
    m.put("jobId", a.jobId);
    m.put("jobTitle", j.title);
    m.put("companyId", j.companyId);
    m.put("candidateId", a.candidateId);
    m.put("candidateName", users.findById(a.candidateId).orElseThrow().name);
    m.put("status", a.status);
    m.put("submittedAt", a.submittedAt);
    m.put("cvId", a.cvId);
    if (detail) {
      try {
        m.put("profileSnapshot", json.readTree(a.profileSnapshot));
      } catch (Exception e) {
        throw new IllegalStateException(e);
      }
      m.put("coverLetter", a.coverLetter);
      m.put(
        "history",
        history
          .findByApplicationIdOrderByOccurredAtAscIdAsc(a.id)
          .stream()
          .map(h -> {
            var x = new LinkedHashMap<String, Object>();
            x.put("fromStatus", h.fromStatus);
            x.put("toStatus", h.toStatus);
            x.put("occurredAt", h.occurredAt);
            x.put("reason", h.reason);
            return x;
          })
          .toList()
      );
    }
    return m;
  }
}
