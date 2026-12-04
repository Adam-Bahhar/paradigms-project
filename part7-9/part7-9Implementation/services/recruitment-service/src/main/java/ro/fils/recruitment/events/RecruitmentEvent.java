package ro.fils.recruitment.events;

import java.time.Instant;
import java.util.List;

public record RecruitmentEvent(
  String eventId,
  String eventType,
  String aggregateType,
  Long aggregateId,
  long aggregateVersion,
  Instant occurredAt,
  String correlationId,
  List<Recipient> recipients,
  String title,
  String body,
  String targetType,
  Long targetId
) {
  public record Recipient(Long id, String role) {}
}
