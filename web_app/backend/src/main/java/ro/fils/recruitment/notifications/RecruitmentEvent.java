package ro.fils.recruitment.notifications;

import java.time.Instant;
import java.util.*;

public record RecruitmentEvent(
  UUID eventId,
  RecruitmentEventType type,
  Long applicationId,
  Long interviewId,
  Long candidateUserId,
  Long companyId,
  Instant occurredAt,
  Map<String, String> displayData
) {}
