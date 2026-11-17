package ro.fils.recruitment.notifications;

import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.*;

@Component
public class RecruitmentEventPublisher {

  private final CopyOnWriteArrayList<RecruitmentObserver> observers =
    new CopyOnWriteArrayList<>();

  public void subscribe(RecruitmentObserver observer) {
    observers.addIfAbsent(observer);
  }

  public void unsubscribe(RecruitmentObserver observer) {
    observers.remove(observer);
  }

  public void publish(RecruitmentEvent event) {
    for (var observer : observers) {
      try {
        observer.onEvent(event);
      } catch (Exception e) {
        org.slf4j.LoggerFactory.getLogger(getClass()).warn(
          "Notification observer failed: {}",
          e.getClass().getSimpleName()
        );
      }
    }
  }

  public void afterCommit(RecruitmentEvent event) {
    if (
      !TransactionSynchronizationManager.isSynchronizationActive()
    ) throw new IllegalStateException(
      "Recruitment events require a business transaction"
    );
    TransactionSynchronizationManager.registerSynchronization(
      new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          publish(event);
        }
      }
    );
  }
}
