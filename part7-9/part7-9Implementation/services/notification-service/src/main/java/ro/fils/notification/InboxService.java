package ro.fils.notification;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InboxService {

  private final InboxRepository inbox;
  private final ProcessedRepository processed;
  private final Clock clock;

  public InboxService(InboxRepository i, ProcessedRepository p, Clock c) {
    inbox = i;
    processed = p;
    clock = c;
  }

  @Transactional
  public void accept(Envelope e) {
    if (processed.existsById(e.eventId())) return;
    for (var m : e.messages()) {
      var row = new InboxItem();
      row.eventId = e.eventId();
      row.recipientId = m.recipientId();
      row.type = m.type();
      row.title = m.title();
      row.body = m.body();
      row.targetType = m.targetType();
      row.targetId = m.targetId();
      row.occurredAt = e.occurredAt();
      inbox.save(row);
    }
    var marker = new ProcessedEvent();
    marker.eventId = e.eventId();
    marker.processedAt = clock.instant();
    processed.saveAndFlush(marker);
  }

  @Transactional
  public InboxItem read(Long id, Long recipient) {
    var row = inbox
      .findByIdAndRecipientId(id, recipient)
      .orElseThrow(() ->
        new org.springframework.web.server.ResponseStatusException(
          org.springframework.http.HttpStatus.NOT_FOUND
        )
      );
    if (row.readAt == null) row.readAt = clock.instant();
    return inbox.save(row);
  }
}
