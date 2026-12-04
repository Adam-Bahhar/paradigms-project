package ro.fils.recruitment.events;

import java.time.Instant;
import java.util.List;

public record NotificationEnvelope(
  int schemaVersion,
  String eventId,
  String eventType,
  Instant occurredAt,
  String aggregateType,
  Long aggregateId,
  long aggregateVersion,
  String correlationId,
  List<Message> messages
) {
  public record Message(
    Long recipientId,
    String type,
    String title,
    String body,
    String targetType,
    Long targetId
  ) {}
}
