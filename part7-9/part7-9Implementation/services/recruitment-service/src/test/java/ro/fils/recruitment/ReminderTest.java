package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ro.fils.recruitment.events.EventService;
import ro.fils.recruitment.interviews.ReminderWorker;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;

class ReminderTest {
  final Instant now = Instant.parse("2026-12-04T12:00:00Z");
  final InterviewRepository interviews = mock(InterviewRepository.class);
  final JobApplicationRepository applications = mock(JobApplicationRepository.class);
  final UserAccountRepository users = mock(UserAccountRepository.class);
  final ReminderRecordRepository records = mock(ReminderRecordRepository.class);
  final EventService events = mock(EventService.class);
  final ReminderWorker worker = new ReminderWorker(interviews, applications, users, records, events, Clock.fixed(now, ZoneOffset.UTC));
  Interview interview;
  JobApplication application;

  @BeforeEach void fixture() {
    application = new JobApplication(); application.id=1L; application.candidateId=2L; application.status="INTERVIEW";
    interview = new Interview(); interview.id=3L; interview.applicationId=1L; interview.status="SCHEDULED";
    interview.startsAt=now.plusSeconds(86400); interview.timeZone="Europe/Bucharest";
    var user=new UserAccount(); user.id=2L; user.role="CANDIDATE";
    when(interviews.findById(3L)).thenReturn(Optional.of(interview));
    when(interviews.lockById(3L)).thenReturn(Optional.of(interview));
    when(applications.lockById(1L)).thenReturn(Optional.of(application));
    when(users.findById(2L)).thenReturn(Optional.of(user));
  }

  @Test void exactTwentyFourHourBoundaryIsEligible() {
    worker.check(3L);
    verify(records).saveAndFlush(argThat(r->r.interviewId.equals(3L)&&r.scheduleVersion==1&&r.recipientId.equals(2L)));
    verify(events).record(eq("INTERVIEW_REMINDER"),eq("INTERVIEW"),eq(3L),eq(1L),anyList(),anyString(),anyString(),eq("INTERVIEW"),eq(3L));
  }
  @Test void startAndPastAndOutsideWindowAreSuppressed() {
    for(var instant:new Instant[]{now,now.minusSeconds(1),now.plusSeconds(86401)}) {interview.startsAt=instant;worker.check(3L);}
    verify(records,never()).saveAndFlush(any()); verifyNoInteractions(events);
  }
  @Test void cancelledCompletedAndTerminalApplicationsAreSuppressed() {
    for(String status:new String[]{"CANCELLED","COMPLETED"}) {interview.status=status;worker.check(3L);}
    interview.status="SCHEDULED"; application.status="REJECTED";worker.check(3L);
    verifyNoInteractions(events);
  }
  @Test void sameScheduleIsDeduplicatedAndRescheduleGetsNewKey() {
    when(records.existsByInterviewIdAndScheduleVersionAndRecipientId(3L,1,2L)).thenReturn(true);
    worker.check(3L); verifyNoInteractions(events);
    interview.scheduleVersion=2;worker.check(3L);
    verify(records).saveAndFlush(argThat(r->r.scheduleVersion==2));
  }
}
