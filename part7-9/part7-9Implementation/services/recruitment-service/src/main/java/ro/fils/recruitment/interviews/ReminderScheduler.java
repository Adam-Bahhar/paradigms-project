package ro.fils.recruitment.interviews;

import java.time.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ro.fils.recruitment.repository.InterviewRepository;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
  name = "app.workers-enabled",
  havingValue = "true",
  matchIfMissing = true
)
public class ReminderScheduler {

  private final InterviewRepository interviews;
  private final ReminderWorker worker;
  private final Clock clock;

  public ReminderScheduler(InterviewRepository i, ReminderWorker w, Clock c) {
    interviews = i;
    worker = w;
    clock = c;
  }

  @Scheduled(fixedDelayString = "${app.reminder-delay-ms:60000}")
  public void scan() {
    Instant now = clock.instant();
    for (var i : interviews.findByStatusAndStartsAtAfterAndStartsAtLessThanEqual(
      "SCHEDULED",
      now,
      now.plusSeconds(86400)
    ))
      worker.check(i.id);
  }
}
