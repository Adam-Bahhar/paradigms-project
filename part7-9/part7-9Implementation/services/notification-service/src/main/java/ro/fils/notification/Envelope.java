package ro.fils.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record Envelope(
  @Min(1) @Max(1) int schemaVersion,
  @NotBlank @Pattern(regexp = "[0-9a-fA-F-]{36}") String eventId,
  @NotBlank
  @Pattern(
    regexp = "APPLICATION_SUBMITTED|APPLICATION_STATUS_CHANGED|INTERVIEW_SCHEDULED|INTERVIEW_RESCHEDULED|INTERVIEW_CANCELLED|INTERVIEW_COMPLETED|INTERVIEW_REMINDER"
  )
  String eventType,
  @NotNull Instant occurredAt,
  @NotBlank @Pattern(regexp = "APPLICATION|INTERVIEW") String aggregateType,
  @NotNull @Positive Long aggregateId,
  @PositiveOrZero long aggregateVersion,
  @NotBlank @Size(max = 100) String correlationId,
  @NotNull @Size(min = 1, max = 100) List<@Valid Message> messages
) {
  public record Message(
    @NotNull @Positive Long recipientId,
    @NotBlank @Size(max = 80) String type,
    @NotBlank @Size(max = 160) String title,
    @NotBlank @Size(max = 1000) String body,
    @NotBlank @Pattern(regexp = "APPLICATION|INTERVIEW") String targetType,
    @NotNull @Positive Long targetId
  ) {}
}
