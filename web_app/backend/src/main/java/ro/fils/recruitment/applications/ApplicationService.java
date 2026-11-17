package ro.fils.recruitment.applications;

import static ro.fils.recruitment.shared.Rules.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.identity.*;
import ro.fils.recruitment.interviews.*;
import ro.fils.recruitment.jobs.*;
import ro.fils.recruitment.notifications.*;

@Service
public class ApplicationService {

  private final JobApplicationRepository applications;
  private final JobPostingRepository jobs;
  private final CandidateProfileRepository candidates;
  private final CvDocumentRepository cvs;
  private final ApplicationStatusHistoryRepository history;
  private final IdentityService identity;
  private final UserRepository users;
  private final JobService jobService;
  private final InterviewRepository interviews;
  private final InterviewService interviewService;
  private final RecruitmentEventPublisher events;
  private final Clock clock;
  private final ObjectMapper json;
  private final ApplicationValidationHandler head;

  public ApplicationService(
    JobApplicationRepository a,
    JobPostingRepository j,
    CandidateProfileRepository c,
    CvDocumentRepository cv,
    ApplicationStatusHistoryRepository h,
    IdentityService i,
    UserRepository u,
    JobService js,
    InterviewRepository ir,
    InterviewService is,
    RecruitmentEventPublisher e,
    Clock k,
    ObjectMapper o
  ) {
    applications = a;
    jobs = j;
    candidates = c;
    cvs = cv;
    history = h;
    identity = i;
    users = u;
    jobService = js;
    interviews = ir;
    interviewService = is;
    events = e;
    clock = k;
    json = o;
    head = new ProfileCompleteHandler();
    head
      .setNext(new JobOpenHandler())
      .setNext(new DuplicateApplicationHandler(a));
  }

  public Object summary(JobApplication a) {
    var p = found(candidates.findById(a.candidateId));
    return map(
      "id",
      a.id,
      "status",
      a.status,
      "version",
      a.version,
      "submittedAt",
      a.submittedAt,
      "candidateName",
      found(users.findById(p.userId)).name,
      "job",
      jobService.dto(found(jobs.findById(a.jobId)))
    );
  }

  public Map<String, Object> detail(Long id) {
    var a = interviewService.authorized(id);
    boolean recruiter = "RECRUITER".equals(identity.currentUser().role);
    @SuppressWarnings("unchecked")
    var out = (Map<String, Object>) summary(a);
    try {
      out.put(
        "submittedProfile",
        json.readValue(a.submittedProfileSnapshot, Map.class)
      );
    } catch (Exception e) {
      throw new IllegalStateException("Invalid snapshot", e);
    }
    var cv = found(cvs.findById(a.submittedCvId));
    out.put(
      "submittedCv",
      map(
        "id",
        cv.id,
        "originalName",
        cv.originalName,
        "sizeBytes",
        cv.sizeBytes
      )
    );
    out.put("coverLetter", a.coverLetter);
    out.put(
      "history",
      history
        .findByApplicationIdOrderByChangedAtAscIdAsc(a.id)
        .stream()
        .map(h -> {
          var u = found(users.findById(h.actorUserId));
          return map(
            "id",
            h.id,
            "oldStatus",
            h.oldStatus,
            "newStatus",
            h.newStatus,
            "changedAt",
            h.changedAt,
            "reason",
            h.reason,
            "actorName",
            u.name,
            "actorRole",
            u.role
          );
        })
        .toList()
    );
    out.put(
      "interviews",
      interviews
        .findByApplicationIdOrderByStartAtAsc(a.id)
        .stream()
        .map(i -> interviewService.dto(i, recruiter))
        .toList()
    );
    return out;
  }

  public Object listMine(String status) {
    return applications
      .findByCandidateId(identity.candidate().id)
      .stream()
      .filter(a -> status == null || status.equals(a.status))
      .map(this::summary)
      .toList();
  }

  public Object listCompanyApplicants(Long jobId, String status) {
    Long company = identity.attached().companyId;
    return applications
      .findAll()
      .stream()
      .filter(a -> found(jobs.findById(a.jobId)).companyId.equals(company))
      .filter(a -> jobId == null || a.jobId.equals(jobId))
      .filter(a -> status == null || status.equals(a.status))
      .map(this::summary)
      .toList();
  }

  private void history(JobApplication a, String old, String reason) {
    var h = new ApplicationStatusHistory();
    h.applicationId = a.id;
    h.oldStatus = old;
    h.newStatus = a.status;
    h.actorUserId = identity.currentUser().id;
    h.changedAt = clock.instant();
    h.reason = reason;
    history.save(h);
  }

  private void event(JobApplication a, RecruitmentEventType type) {
    var j = found(jobs.findById(a.jobId));
    var c = found(candidates.findById(a.candidateId));
    events.afterCommit(
      new RecruitmentEvent(
        UUID.randomUUID(),
        type,
        a.id,
        null,
        c.userId,
        j.companyId,
        clock.instant(),
        Map.of("title", j.title, "status", a.status)
      )
    );
  }

  @Transactional
  public Object submit(Long jobId, Map<String, Object> in) {
    var p = identity.candidate();
    var j = found(jobs.lockById(jobId));
    var cv = p.currentCvId == null ? null : found(cvs.findById(p.currentCvId));
    head.handle(new ApplicationSubmissionContext(p, j, cv, clock.instant()));
    var a = new JobApplication();
    a.candidateId = p.id;
    a.jobId = j.id;
    a.submittedCvId = cv.id;
    a.coverLetter = text(in, "coverLetter", 10000, false);
    a.submittedAt = clock.instant();
    var u = identity.currentUser();
    try {
      a.submittedProfileSnapshot = json.writeValueAsString(
        map(
          "schemaVersion",
          1,
          "name",
          u.name,
          "email",
          u.email,
          "summary",
          p.summary,
          "skills",
          p.skills,
          "education",
          p.education,
          "experience",
          p.experience
        )
      );
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    applications.saveAndFlush(a);
    history(a, null, null);
    event(a, RecruitmentEventType.ApplicationSubmitted);
    return detail(a.id);
  }

  @Transactional
  public Object changeStatus(Long id, Map<String, Object> in) {
    var a = found(applications.lockById(id));
    identity.company(found(jobs.findById(a.jobId)).companyId);
    String target = text(in, "target", 30, true);
    require(
      Set.of("SCREENING", "INTERVIEW", "OFFERED", "HIRED", "REJECTED").contains(
        target
      ),
      400,
      "INVALID_INPUT",
      "Choose a recruiter transition"
    );
    return transition(a, target, in);
  }

  @Transactional
  public Object withdraw(Long id, Map<String, Object> in) {
    var a = found(applications.lockById(id));
    require(
      identity.candidate().id.equals(a.candidateId),
      403,
      "FORBIDDEN",
      "This application is private"
    );
    return transition(a, "WITHDRAWN", in);
  }

  private Object transition(
    JobApplication a,
    String target,
    Map<String, Object> in
  ) {
    version(a.version, in);
    if ("OFFERED".equals(target)) require(
      interviews
        .findByApplicationIdOrderByStartAtAsc(a.id)
        .stream()
        .noneMatch(i -> "SCHEDULED".equals(i.status)),
      409,
      "INTERVIEWS_PENDING",
      "Complete or cancel scheduled interviews before making an offer"
    );
    String old = a.status;
    a.transitionTo(target);
    history(a, old, text(in, "reason", 1000, false));
    if (
      Set.of("REJECTED", "WITHDRAWN").contains(target)
    ) interviewService.cancelScheduledFor(a.id);
    applications.saveAndFlush(a);
    event(a, RecruitmentEventType.ApplicationStatusChanged);
    return detail(a.id);
  }
}
