package ro.fils.recruitment.notifications;

import org.springframework.stereotype.Component;

@Component
public class CandidateNotificationObserver implements RecruitmentObserver {

  private final NotificationService notes;

  public CandidateNotificationObserver(
    NotificationService n,
    RecruitmentEventPublisher p
  ) {
    notes = n;
    p.subscribe(this);
  }

  public void onEvent(RecruitmentEvent e) {
    if (e.type() == RecruitmentEventType.ApplicationSubmitted) return;
    String message = switch (e.type()) {
      case ApplicationStatusChanged -> "Application for " +
        e.displayData().get("title") +
        " is now " +
        e.displayData().get("status");
      case InterviewScheduled -> "Interview scheduled: " +
        e.displayData().get("schedule");
      case InterviewRescheduled -> "Interview updated: " +
        e.displayData().get("schedule");
      case InterviewCancelled -> "Interview cancelled for " +
        e.displayData().get("title");
      default -> "Application updated";
    };
    notes.create(
      e.candidateUserId(),
      e.type().name(),
      message,
      e.interviewId() == null ? "APPLICATION" : "INTERVIEW",
      e.interviewId() == null ? e.applicationId() : e.interviewId()
    );
  }
}
