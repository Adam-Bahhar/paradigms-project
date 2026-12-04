package ro.fils.recruitment.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.concurrent.TimeUnit;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ro.fils.recruitment.repository.OutboxEventRepository;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
  name = "app.workers-enabled",
  havingValue = "true",
  matchIfMissing = true
)
public class OutboxDispatcher {

  private final OutboxEventRepository outbox;
  private final RecruitmentEventPublisher publisher;
  private final ObjectMapper json;
  private final RabbitTemplate rabbit;
  private final TransactionTemplate tx;
  private final Clock clock;

  public OutboxDispatcher(
    OutboxEventRepository o,
    RecruitmentEventPublisher p,
    ObjectMapper j,
    RabbitTemplate r,
    PlatformTransactionManager t,
    Clock c
  ) {
    outbox = o;
    publisher = p;
    json = j;
    rabbit = r;
    tx = new TransactionTemplate(t);
    clock = c;
  }

  @Scheduled(fixedDelayString = "${app.outbox-delay-ms:2000}")
  public void dispatch() {
    for (var row : outbox.findTop25ByStatusAndNextAttemptAtLessThanEqualOrderById(
      "PENDING",
      clock.instant()
    )) {
      tx.executeWithoutResult(status -> {
        var e = outbox.lockById(row.id).orElseThrow();
        if (!"PENDING".equals(e.status)) return;
        try {
          var event = json.readValue(e.payload, RecruitmentEvent.class);
          var envelope = publisher.publish(event);
          byte[] bytes = json.writeValueAsBytes(envelope);
          var props = new MessageProperties();
          props.setContentType("application/json");
          props.setMessageId(e.eventId);
          props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
          var correlation = new CorrelationData(e.eventId);
          rabbit.send(
            "recruitment.events.v1",
            "notification.requested.v1",
            new Message(bytes, props),
            correlation
          );
          var confirm = correlation.getFuture().get(3, TimeUnit.SECONDS);
          if (
            !confirm.isAck() || correlation.getReturned() != null
          ) throw new IllegalStateException(
            "Broker did not route and confirm event"
          );
          e.status = "SENT";
          e.lastError = null;
        } catch (Exception failure) {
          e.attempts++;
          e.nextAttemptAt = clock
            .instant()
            .plusSeconds(Math.min(300, 1L << Math.min(8, e.attempts)));
          e.lastError =
            "Delivery pending; " + failure.getClass().getSimpleName();
        }
        outbox.save(e);
      });
    }
  }
}
