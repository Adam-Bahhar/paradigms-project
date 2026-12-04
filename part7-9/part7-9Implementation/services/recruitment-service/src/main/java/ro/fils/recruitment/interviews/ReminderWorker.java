package ro.fils.recruitment.interviews;

import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.events.EventService;
import ro.fils.recruitment.model.ReminderRecord;
import ro.fils.recruitment.repository.*;

@Service
public class ReminderWorker {

  private final InterviewRepository interviews;
  private final JobApplicationRepository applications;
  private final UserAccountRepository users;
  private final ReminderRecordRepository records;
  private final EventService events;
  private final Clock clock;

  public ReminderWorker(
    InterviewRepository i,
    JobApplicationRepository a,
    UserAccountRepository u,
    ReminderRecordRepository r,
    EventService e,
    Clock c
  ) {
    interviews = i;
    applications = a;
    users = u;
    records = r;
    events = e;
    clock = c;
  }

  @Transactional
  public void check(Long id) {
    var initial = interviews.findById(id).orElseThrow();
    var app = applications.lockById(initial.applicationId).orElseThrow();
    var i = interviews.lockById(id).orElseThrow();
    Instant now = clock.instant();
    if (
      !"SCHEDULED".equals(i.status) ||
      !"INTERVIEW".equals(app.status) ||
      !i.startsAt.isAfter(now) ||
      i.startsAt.isAfter(now.plusSeconds(86400)) ||
      records.existsByInterviewIdAndScheduleVersionAndRecipientId(
        i.id,
        i.scheduleVersion,
        app.candidateId
      )
    ) return;
    var row = new ReminderRecord();
    row.interviewId = i.id;
    row.scheduleVersion = i.scheduleVersion;
    row.recipientId = app.candidateId;
    records.saveAndFlush(row);
    events.record(
      "INTERVIEW_REMINDER",
      "INTERVIEW",
      i.id,
      i.scheduleVersion,
      List.of(users.findById(app.candidateId).orElseThrow()),
      "Upcoming interview",
      "Your interview starts " +
        ro.fils.recruitment.shared.DisplayTime.format(i.startsAt,i.timeZone) +
        ". Open it for current details.",
      "INTERVIEW",
      i.id
    );
  }
}
