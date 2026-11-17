package ro.fils.recruitment.notifications;

import org.springframework.stereotype.Component;
import ro.fils.recruitment.company.RecruiterProfileRepository;

@Component
public class RecruiterNotificationObserver implements RecruitmentObserver {

  private final NotificationService notes;
  private final RecruiterProfileRepository recruiters;

  public RecruiterNotificationObserver(
    NotificationService n,
    RecruiterProfileRepository r,
    RecruitmentEventPublisher p
  ) {
    notes = n;
    recruiters = r;
    p.subscribe(this);
  }

  public void onEvent(RecruitmentEvent e) {
    if (e.type() != RecruitmentEventType.ApplicationSubmitted) return;
    for (var r : recruiters.findByCompanyId(e.companyId()))
      notes.create(
        r.userId,
        e.type().name(),
        "New application for " + e.displayData().get("title"),
        "APPLICATION",
        e.applicationId()
      );
  }
}
