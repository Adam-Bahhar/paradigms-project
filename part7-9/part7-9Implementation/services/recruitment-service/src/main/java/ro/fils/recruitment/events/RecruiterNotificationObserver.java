package ro.fils.recruitment.events;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RecruiterNotificationObserver implements RecruitmentObserver {

  public List<NotificationEnvelope.Message> onEvent(RecruitmentEvent e) {
    return e
      .recipients()
      .stream()
      .filter(r -> "RECRUITER".equals(r.role()))
      .map(r ->
        new NotificationEnvelope.Message(
          r.id(),
          e.eventType(),
          e.title(),
          e.body(),
          e.targetType(),
          e.targetId()
        )
      )
      .toList();
  }
}
