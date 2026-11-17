package ro.fils.recruitment.notifications;

import jakarta.persistence.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.applications.*;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.interviews.*;

@Service
public class InterviewReminderWorker {

  private final InterviewRepository interviews;
  private final JobApplicationRepository applications;
  private final CandidateProfileRepository candidates;
  private final NotificationRepository notes;
  private final EntityManager em;

  public InterviewReminderWorker(
    InterviewRepository i,
    JobApplicationRepository a,
    CandidateProfileRepository c,
    NotificationRepository n,
    EntityManager e
  ) {
    interviews = i;
    applications = a;
    candidates = c;
    notes = n;
    em = e;
  }

  @Transactional
  public void createReminderOnce(Long id, Instant now) {
    var preliminary = interviews.findById(id).orElse(null);
    if (preliminary == null) return;
    var a = applications.lockById(preliminary.applicationId).orElseThrow();
    em.refresh(preliminary, LockModeType.PESSIMISTIC_WRITE);
    var i = preliminary;
    if (
      !"SCHEDULED".equals(i.status) ||
      !i.startAt.isAfter(now) ||
      i.startAt.isAfter(now.plus(Duration.ofHours(24))) ||
      JobApplication.terminal(a.status)
    ) return;
    var c = candidates.findById(a.candidateId).orElseThrow();
    String key = "REMINDER:" + c.userId + ":" + i.id + ":" + i.scheduleVersion;
    if (notes.existsByReminderKey(key)) return;
    var n = new Notification();
    n.recipientUserId = c.userId;
    n.type = "INTERVIEW_REMINDER";
    n.message =
      "Upcoming interview: " + i.startAt.atZone(ZoneId.of(i.displayZone));
    n.targetType = "INTERVIEW";
    n.targetId = i.id;
    n.createdAt = now;
    n.reminderKey = key;
    notes.saveAndFlush(n);
  }
}
