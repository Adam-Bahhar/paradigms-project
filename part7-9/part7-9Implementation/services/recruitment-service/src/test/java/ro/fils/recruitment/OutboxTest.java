package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import ro.fils.recruitment.events.*;
import ro.fils.recruitment.model.OutboxEvent;
import ro.fils.recruitment.repository.OutboxEventRepository;

class OutboxTest {
  @ParameterizedTest
  @ValueSource(strings = {"ack", "nack", "returned", "timeout"})
  void brokerOutcomeControlsSentStateWithoutLosingStableEventId(String outcome) throws Exception {
    var now = Instant.parse("2026-12-01T10:00:00Z");
    var json = new ObjectMapper().findAndRegisterModules();
    var event = new RecruitmentEvent(UUID.randomUUID().toString(), "APPLICATION_SUBMITTED", "APPLICATION", 7L, 0, now, UUID.randomUUID().toString(), List.of(new RecruitmentEvent.Recipient(3L, "RECRUITER")), "New application", "Emma applied for Java Developer.", "APPLICATION", 7L);
    var row = new OutboxEvent(); row.id = 1L; row.eventId = event.eventId(); row.payload = json.writeValueAsString(event); row.nextAttemptAt = now;
    var outbox = mock(OutboxEventRepository.class);
    when(outbox.findTop25ByStatusAndNextAttemptAtLessThanEqualOrderById("PENDING", now)).thenReturn(List.of(row));
    when(outbox.lockById(1L)).thenReturn(Optional.of(row));
    var manager = mock(PlatformTransactionManager.class);
    when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    var rabbit = mock(RabbitTemplate.class);
    doAnswer(call -> {
      Message message = call.getArgument(2);
      CorrelationData correlation = call.getArgument(3);
      assertEquals(event.eventId(), message.getMessageProperties().getMessageId());
      assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
      if (outcome.equals("returned")) correlation.setReturned(new ReturnedMessage(message, 312, "NO_ROUTE", "recruitment.events.v1", "notification.requested.v1"));
      if (!outcome.equals("timeout")) correlation.getFuture().complete(new CorrelationData.Confirm(!outcome.equals("nack"), null));
      return null;
    }).when(rabbit).send(eq("recruitment.events.v1"), eq("notification.requested.v1"), any(Message.class), any(CorrelationData.class));
    var publisher = new RecruitmentEventPublisher(new CandidateNotificationObserver(), new RecruiterNotificationObserver());
    new OutboxDispatcher(outbox, publisher, json, rabbit, manager, Clock.fixed(now, ZoneOffset.UTC)).dispatch();
    assertEquals(event.eventId(), row.eventId);
    if (outcome.equals("ack")) {
      assertEquals("SENT", row.status); assertEquals(0, row.attempts); assertNull(row.lastError);
    } else {
      assertEquals("PENDING", row.status); assertEquals(1, row.attempts); assertTrue(row.nextAttemptAt.isAfter(now)); assertNotNull(row.lastError);
    }
    verify(outbox).save(row);
    verify(manager).commit(any());
  }
}
