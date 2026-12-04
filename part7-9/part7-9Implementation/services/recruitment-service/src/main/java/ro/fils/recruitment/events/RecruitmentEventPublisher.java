package ro.fils.recruitment.events;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

@Component
public class RecruitmentEventPublisher {

  private final List<RecruitmentObserver> observers =
    new CopyOnWriteArrayList<>();

  public RecruitmentEventPublisher(
    CandidateNotificationObserver c,
    RecruiterNotificationObserver r
  ) {
    subscribe(c);
    subscribe(r);
  }

  public void subscribe(RecruitmentObserver o) {
    if (!observers.contains(o)) observers.add(o);
  }

  public void unsubscribe(RecruitmentObserver o) {
    observers.remove(o);
  }

  public NotificationEnvelope publish(RecruitmentEvent e) {
    List<NotificationEnvelope.Message> messages = new ArrayList<>();
    boolean failed = false;
    for (var o : observers) {
      try {
        messages.addAll(o.onEvent(e));
      } catch (RuntimeException x) {
        failed = true;
      }
    }
    if (failed) throw new IllegalStateException(
      "Observer mapping failed; retry event"
    );
    return new NotificationEnvelope(
      1,
      e.eventId(),
      e.eventType(),
      e.occurredAt(),
      e.aggregateType(),
      e.aggregateId(),
      e.aggregateVersion(),
      e.correlationId(),
      messages
    );
  }
}
