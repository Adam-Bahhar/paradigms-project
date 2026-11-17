package ro.fils.recruitment.notifications;

import java.time.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ro.fils.recruitment.interviews.InterviewRepository;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
  name = "app.reminders-enabled",
  havingValue = "true",
  matchIfMissing = true
)
@Component
public class InterviewReminderScheduler {

  private final InterviewRepository interviews;
  private final InterviewReminderWorker worker;
  private final Clock clock;

  public InterviewReminderScheduler(
    InterviewRepository i,
    InterviewReminderWorker w,
    Clock c
  ) {
    interviews = i;
    worker = w;
    clock = c;
  }

  @Scheduled(initialDelay = 2000, fixedDelay = 60000)
  public void checkUpcomingInterviews() {
    Instant now = clock.instant();
    for (var i : interviews.findByStatusAndStartAtGreaterThanAndStartAtLessThanEqual(
      "SCHEDULED",
      now,
      now.plus(Duration.ofHours(24))
    ))
      try {
        worker.createReminderOnce(i.id, now);
      } catch (Exception e) {
        org.slf4j.LoggerFactory.getLogger(getClass()).warn(
          "Reminder processing failed: {}",
          e.getClass().getSimpleName()
        );
      }
  }
}
