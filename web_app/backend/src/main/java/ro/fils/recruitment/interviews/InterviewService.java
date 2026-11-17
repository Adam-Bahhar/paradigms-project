package ro.fils.recruitment.interviews;

import static ro.fils.recruitment.shared.Rules.*;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.applications.*;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.company.*;
import ro.fils.recruitment.identity.*;
import ro.fils.recruitment.jobs.*;
import ro.fils.recruitment.notifications.*;

@Service
public class InterviewService {

  private final InterviewRepository interviews;
  private final JobApplicationRepository applications;
  private final JobPostingRepository jobs;
  private final IdentityService identity;
  private final RecruiterProfileRepository recruiters;
  private final CandidateProfileRepository candidates;
  private final UserRepository users;
  private final RecruitmentEventPublisher events;
  private final Clock clock;
  private final EntityManager em;

  public InterviewService(
    InterviewRepository i,
    JobApplicationRepository a,
    JobPostingRepository j,
    IdentityService u,
    RecruiterProfileRepository r,
    CandidateProfileRepository c,
    UserRepository users,
    RecruitmentEventPublisher e,
    Clock k,
    EntityManager em
  ) {
    interviews = i;
    applications = a;
    jobs = j;
    identity = u;
    recruiters = r;
    candidates = c;
    this.users = users;
    events = e;
    clock = k;
    this.em = em;
  }

  public JobApplication authorized(Long id) {
    var a = found(applications.findById(id));
    if ("CANDIDATE".equals(identity.currentUser().role)) require(
      identity.candidate().id.equals(a.candidateId),
      403,
      "FORBIDDEN",
      "This application is private"
    );
    else identity.company(found(jobs.findById(a.jobId)).companyId);
    return a;
  }

  public Map<String, Object> dto(Interview i, boolean recruiter) {
    var r = found(recruiters.findById(i.interviewerRecruiterId));
    var result = map(
      "id",
      i.id,
      "applicationId",
      i.applicationId,
      "interviewer",
      found(users.findById(r.userId)).name,
      "interviewerRecruiterId",
      i.interviewerRecruiterId,
      "startAt",
      i.startAt,
      "endAt",
      i.endAt,
      "displayZone",
      i.displayZone,
      "mode",
      i.mode,
      "meetingDetails",
      i.meetingDetails,
      "status",
      i.status,
      "version",
      i.version,
      "scheduleVersion",
      i.scheduleVersion
    );
    if (recruiter) result.put("privateFeedback", i.privateFeedback);
    return result;
  }

  public Object detail(Long id) {
    var i = found(interviews.findById(id));
    authorized(i.applicationId);
    return dto(i, "RECRUITER".equals(identity.currentUser().role));
  }

  public Object listMine() {
    boolean r = "RECRUITER".equals(identity.currentUser().role);
    Long owner = r ? identity.attached().companyId : identity.candidate().id;
    return interviews
      .findAll()
      .stream()
      .filter(i -> {
        var a = found(applications.findById(i.applicationId));
        return r
          ? found(jobs.findById(a.jobId)).companyId.equals(owner)
          : a.candidateId.equals(owner);
      })
      .sorted(Comparator.comparing(i -> i.startAt))
      .map(i -> dto(i, r))
      .toList();
  }

  private JobApplication lock(Long id) {
    var a = found(applications.lockById(id));
    identity.company(found(jobs.findById(a.jobId)).companyId);
    return a;
  }

  private void fields(Interview i, Map<String, Object> in, JobApplication a) {
    require(
      "INTERVIEW".equals(a.status),
      409,
      "INVALID_STAGE",
      "Application must be at the interview stage"
    );
    Instant start = instant(in, "startAt"),
      end = instant(in, "endAt");
    require(
      start != null &&
        end != null &&
        start.isAfter(clock.instant()) &&
        end.isAfter(start),
      400,
      "INVALID_TIME",
      "Choose a future start and an end after start"
    );
    String zone = text(in, "displayZone", 100, true);
    try {
      ZoneId.of(zone);
    } catch (Exception e) {
      throw new Failure(400, "INVALID_ZONE", "Choose a valid IANA time zone");
    }
    String mode = text(in, "mode", 30, true);
    require(
      Set.of("ONLINE", "IN_PERSON").contains(mode),
      400,
      "INVALID_INPUT",
      "Choose interview mode"
    );
    String details = text(in, "meetingDetails", 1000, true);
    if ("ONLINE".equals(mode)) url(details, "meetingDetails");
    Long recruiterId =
      in.get("interviewerRecruiterId") == null
        ? identity.attached().id
        : number(in, "interviewerRecruiterId");
    var r = found(recruiters.findById(recruiterId));
    require(
      Objects.equals(r.companyId, found(jobs.findById(a.jobId)).companyId),
      403,
      "FORBIDDEN",
      "Interviewer must belong to this company"
    );
    i.startAt = start;
    i.endAt = end;
    i.displayZone = zone;
    i.mode = mode;
    i.meetingDetails = details;
    i.interviewerRecruiterId = recruiterId;
  }

  private void event(Interview i, JobApplication a, RecruitmentEventType type) {
    var j = found(jobs.findById(a.jobId));
    var c = found(candidates.findById(a.candidateId));
    events.afterCommit(
      new RecruitmentEvent(
        UUID.randomUUID(),
        type,
        a.id,
        i.id,
        c.userId,
        j.companyId,
        clock.instant(),
        Map.of(
          "title",
          j.title,
          "schedule",
          i.startAt.atZone(ZoneId.of(i.displayZone)).toString()
        )
      )
    );
  }

  @Transactional
  public Object schedule(Long id, Map<String, Object> in) {
    var a = lock(id);
    var i = new Interview();
    i.applicationId = a.id;
    fields(i, in, a);
    em.lock(a, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
    interviews.saveAndFlush(i);
    event(i, a, RecruitmentEventType.InterviewScheduled);
    return dto(i, true);
  }

  @Transactional
  public Object reschedule(Long id, Map<String, Object> in) {
    var preliminary = found(interviews.findById(id));
    var a = lock(preliminary.applicationId);
    em.refresh(preliminary, LockModeType.PESSIMISTIC_WRITE);
    var i = preliminary;
    version(i.version, in);
    require(
      "SCHEDULED".equals(i.status),
      409,
      "INVALID_STAGE",
      "Only scheduled interviews can be updated"
    );
    var before = List.of(
      i.startAt,
      i.endAt,
      i.displayZone,
      i.mode,
      i.meetingDetails,
      i.interviewerRecruiterId
    );
    fields(i, in, a);
    if (
      !before.equals(
        List.of(
          i.startAt,
          i.endAt,
          i.displayZone,
          i.mode,
          i.meetingDetails,
          i.interviewerRecruiterId
        )
      )
    ) {
      i.scheduleVersion++;
      em.lock(a, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
      interviews.saveAndFlush(i);
      event(i, a, RecruitmentEventType.InterviewRescheduled);
    }
    return dto(i, true);
  }

  @Transactional
  public Object action(Long id, Map<String, Object> in, String action) {
    var i = found(interviews.findById(id));
    var a = lock(i.applicationId);
    em.refresh(i, LockModeType.PESSIMISTIC_WRITE);
    version(i.version, in);
    if ("feedback".equals(action)) {
      require(
        "COMPLETED".equals(i.status),
        409,
        "INVALID_STAGE",
        "Feedback is available after completion"
      );
      i.privateFeedback = text(in, "feedback", 10000, false);
    } else {
      require(
        "SCHEDULED".equals(i.status),
        409,
        "INVALID_STAGE",
        "Interview is no longer scheduled"
      );
      if ("cancel".equals(action)) {
        i.cancel();
        event(i, a, RecruitmentEventType.InterviewCancelled);
      } else {
        require(
          !clock.instant().isBefore(i.startAt),
          409,
          "INVALID_TIME",
          "Complete the interview after it starts"
        );
        i.complete(text(in, "feedback", 10000, false));
      }
    }
    em.lock(a, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
    return dto(interviews.saveAndFlush(i), true);
  }

  public void cancelScheduledFor(Long applicationId) {
    var a = found(applications.findById(applicationId));
    for (var i : interviews.findByApplicationIdOrderByStartAtAsc(applicationId))
      if ("SCHEDULED".equals(i.status)) {
        i.cancel();
        interviews.save(i);
        event(i, a, RecruitmentEventType.InterviewCancelled);
      }
  }
}
