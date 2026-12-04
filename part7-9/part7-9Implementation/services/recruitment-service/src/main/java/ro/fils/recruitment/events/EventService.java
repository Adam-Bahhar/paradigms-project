package ro.fils.recruitment.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;

@Service
public class EventService {

  private final OutboxEventRepository outbox;
  private final ObjectMapper json;
  private final Clock clock;

  public EventService(OutboxEventRepository o, ObjectMapper j, Clock c) {
    outbox = o;
    json = j;
    clock = c;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void record(
    String type,
    String aggregate,
    Long id,
    long version,
    List<UserAccount> recipients,
    String title,
    String body,
    String targetType,
    Long targetId
  ) {
    recordAt(type,aggregate,id,version,recipients,title,body,targetType,targetId,clock.instant());
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void recordAt(String type,String aggregate,Long id,long version,List<UserAccount> recipients,String title,String body,String targetType,Long targetId,Instant occurredAt) {
    if (occurredAt.isAfter(clock.instant())) throw new IllegalArgumentException("An event cannot occur in the future");
    if (recipients.isEmpty()) return;
    String eventId = UUID.randomUUID().toString();
    Instant now = clock.instant();
    var event = new RecruitmentEvent(
      eventId,
      type,
      aggregate,
      id,
      version,
      occurredAt,
      eventId,
      recipients
        .stream()
        .map(u -> new RecruitmentEvent.Recipient(u.id, u.role))
        .toList(),
      title,
      body,
      targetType,
      targetId
    );
    var row = new OutboxEvent();
    row.eventId = eventId;
    row.createdAt = now;
    row.nextAttemptAt = now;
    try {
      row.payload = json.writeValueAsString(event);
    } catch (Exception e) {
      throw new IllegalStateException("Cannot serialize recruitment event", e);
    }
    outbox.save(row);
  }
}
