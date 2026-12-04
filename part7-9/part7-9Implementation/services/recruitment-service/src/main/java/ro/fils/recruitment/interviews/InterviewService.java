package ro.fils.recruitment.interviews;

import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.applications.ApplicationService;
import ro.fils.recruitment.events.EventService;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.*;

@Service
public class InterviewService {

  public record Values(
    @NotNull Instant startsAt,
    @NotNull Instant endsAt,
    @NotBlank @Size(max = 80) String timeZone,
    @NotBlank @Pattern(regexp = "ONLINE|IN_PERSON") String mode,
    @NotBlank @Size(max = 500) String details,
    long version
  ) {}

  public record Action(
    @NotBlank @Pattern(regexp = "COMPLETE|CANCEL|FEEDBACK") String action,
    @Size(max = 16000) String feedback,
    long version
  ) {}

  private final InterviewRepository interviews;
  private final JobApplicationRepository applications;
  private final UserAccountRepository users;
  private final JobPostingRepository jobs;
  private final ApplicationService appService;
  private final EventService events;
  private final Clock clock;

  public InterviewService(
    InterviewRepository i,
    JobApplicationRepository a,
    UserAccountRepository u,
    JobPostingRepository j,
    ApplicationService s,
    EventService e,
    Clock c
  ) {
    interviews = i;
    applications = a;
    users = u;
    jobs = j;
    appService = s;
    events = e;
    clock = c;
  }

  public Interview get(Long id) {
    return interviews.findById(id).orElseThrow(ApiException::missing);
  }

  public void validate(Values v) {
    if (
      !v.startsAt().isAfter(clock.instant()) ||
      !v.endsAt().isAfter(v.startsAt())
    ) throw ApiException.bad(
      "Choose a future start and an end after the start."
    );
    try {
      ZoneId.of(v.timeZone());
    } catch (DateTimeException e) {
      throw ApiException.bad("Choose a valid IANA time zone.");
    }
    if ("ONLINE".equals(v.mode())) Rules.url(v.details());
  }

  private void fields(Interview i, Values v) {
    validate(v);
    i.startsAt = v.startsAt();
    i.endsAt = v.endsAt();
    i.timeZone = v.timeZone();
    i.mode = v.mode();
    i.details = v.details();
  }

  private void notify(
    Interview i,
    JobApplication a,
    String type,
    String title
  ) {
    var j = jobs.findById(a.jobId).orElseThrow();
    events.record(
      type,
      "INTERVIEW",
      i.id,
      i.version,
      List.of(users.findById(a.candidateId).orElseThrow()),
      title,
      j.title +
        " — " +
        ro.fils.recruitment.shared.DisplayTime.format(i.startsAt,i.timeZone) +
        ". Open the interview for current details.",
      "INTERVIEW",
      i.id
    );
  }

  @Transactional
  public Interview create(UserAccount actor, Long appId, Values v) {
    Rules.role(actor, "RECRUITER");
    var a = applications.lockById(appId).orElseThrow(ApiException::missing);
    appService.authorize(actor, a);
    if (!"INTERVIEW".equals(a.status)) throw ApiException.conflict(
      "Move the application to INTERVIEW before scheduling."
    );
    var i = new Interview();
    i.applicationId = a.id;
    i.recruiterId = actor.id;
    fields(i, v);
    interviews.saveAndFlush(i);
    notify(i, a, "INTERVIEW_SCHEDULED", "Interview scheduled");
    return i;
  }

  @Transactional
  public Interview update(UserAccount actor, Long id, Values v) {
    Rules.role(actor, "RECRUITER");
    var initial = get(id);
    var a = applications
      .lockById(initial.applicationId)
      .orElseThrow(ApiException::missing);
    appService.authorize(actor, a);
    var i = interviews.lockById(id).orElseThrow(ApiException::missing);
    Rules.version(i, v.version());
    if (
      !"INTERVIEW".equals(a.status) || !"SCHEDULED".equals(i.status)
    ) throw ApiException.conflict(
      "Only an active interview-stage application can be rescheduled."
    );
    fields(i, v);
    i.scheduleVersion++;
    interviews.saveAndFlush(i);
    notify(i, a, "INTERVIEW_RESCHEDULED", "Interview rescheduled");
    return i;
  }

  @Transactional
  public Interview action(UserAccount actor, Long id, Action v) {
    Rules.role(actor, "RECRUITER");
    var initial = get(id);
    var a = applications
      .lockById(initial.applicationId)
      .orElseThrow(ApiException::missing);
    appService.authorize(actor, a);
    var i = interviews.lockById(id).orElseThrow(ApiException::missing);
    Rules.version(i, v.version());
    switch (v.action()) {
      case "FEEDBACK" -> {
        if (!"COMPLETED".equals(i.status)) throw ApiException.conflict(
          "Record feedback only after completing the interview."
        );
        i.feedback = v.feedback();
      }
      case "COMPLETE" -> {
        if (!"SCHEDULED".equals(i.status)) throw ApiException.conflict(
          "Only a scheduled interview can be completed."
        );
        if (i.startsAt.isAfter(clock.instant())) throw ApiException.conflict(
          "An interview cannot be completed before it starts."
        );
        i.status = "COMPLETED";
      }
      case "CANCEL" -> {
        if (!"SCHEDULED".equals(i.status)) throw ApiException.conflict(
          "Only a scheduled interview can be cancelled."
        );
        i.status = "CANCELLED";
      }
    }
    interviews.saveAndFlush(i);
    if (!"FEEDBACK".equals(v.action())) notify(
      i,
      a,
      "COMPLETE".equals(v.action())
        ? "INTERVIEW_COMPLETED"
        : "INTERVIEW_CANCELLED",
      "Interview " + i.status.toLowerCase(Locale.ROOT)
    );
    return i;
  }

  public List<Interview> list(UserAccount actor) {
    return interviews.findByApplicationIdIn(
      appService
        .list(actor)
        .stream()
        .map(a -> a.id)
        .toList()
    );
  }

  public Map<String, Object> view(UserAccount actor, Interview i) {
    var a = applications
      .findById(i.applicationId)
      .orElseThrow(ApiException::missing);
    appService.authorize(actor, a);
    var m = new LinkedHashMap<String, Object>();
    m.put("id", i.id);
    m.put("version", i.version);
    m.put("applicationId", a.id);
    m.put("jobTitle", jobs.findById(a.jobId).orElseThrow().title);
    m.put("candidateName", users.findById(a.candidateId).orElseThrow().name);
    m.put("startsAt", i.startsAt);
    m.put("endsAt", i.endsAt);
    m.put("timeZone", i.timeZone);
    m.put("mode", i.mode);
    m.put("details", i.details);
    m.put("status", i.status);
    m.put("scheduleVersion", i.scheduleVersion);
    if ("RECRUITER".equals(actor.role)) m.put("feedback", i.feedback);
    return m;
  }
}
