package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import ro.fils.recruitment.applications.*;
import ro.fils.recruitment.events.*;
import ro.fils.recruitment.jobs.*;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.shared.*;

class PatternTest {

  @Test
  void builderIsSingleUseEvenAfterBuild() {
    var b = new JobPostingBuilder(1L, 2L).title("Backend Developer");
    assertEquals("Backend Developer", b.build().title);
    assertThrows(IllegalStateException.class, () -> b.title("Changed"));
    assertThrows(IllegalStateException.class, b::build);
    assertThrows(IllegalArgumentException.class, () ->
      new JobPostingBuilder(null, 2L)
    );
  }

  @Test
  void strategiesAreInterchangeableAndStable() {
    var a = new JobPosting();
    a.id = 1L;
    a.publishedAt = Instant.parse("2026-01-01T10:00:00Z");
    a.deadline = a.publishedAt.plusSeconds(10);
    var b = new JobPosting();
    b.id = 2L;
    b.publishedAt = a.publishedAt.plusSeconds(1);
    b.deadline = a.deadline.plusSeconds(1);
    assertEquals(
      List.of(b, a),
      new NewestFirstSortStrategy().sort(List.of(a, b))
    );
    assertEquals(
      List.of(a, b),
      new DeadlineSoonestSortStrategy().sort(List.of(b, a))
    );
    b.deadline = a.deadline;
    assertEquals(
      List.of(a, b),
      new DeadlineSoonestSortStrategy().sort(List.of(b, a))
    );
  }

  @Test
  void chainStopsAtFirstFailureAndDeadlineIsExclusive() {
    var u = new UserAccount();
    u.name = "Emma";
    var j = new JobPosting();
    j.status = "PUBLISHED";
    j.deadline = Instant.parse("2026-01-01T10:00:00Z");
    var chain = new ProfileCompleteHandler();
    chain
      .linkWith(new JobOpenHandler())
      .linkWith(new DuplicateApplicationHandler());
    var e = assertThrows(ApiException.class, () ->
      chain.handle(
        new ApplicationSubmissionContext(u, j, false, true, j.deadline)
      )
    );
    assertEquals(400, e.status);
    u.summary = "Java developer";
    e = assertThrows(ApiException.class, () ->
      chain.handle(
        new ApplicationSubmissionContext(u, j, true, true, j.deadline)
      )
    );
    assertEquals(409, e.status);
    assertTrue(e.getMessage().contains("no longer"));
    e = assertThrows(ApiException.class, () ->
      chain.handle(
        new ApplicationSubmissionContext(
          u,
          j,
          true,
          true,
          j.deadline.minusSeconds(1)
        )
      )
    );
    assertTrue(e.getMessage().contains("already applied"));
    assertDoesNotThrow(() ->
      chain.handle(
        new ApplicationSubmissionContext(
          u,
          j,
          true,
          false,
          j.deadline.minusSeconds(1)
        )
      )
    );
  }

  @Test
  void observerSeparatesRecipientsAndRetainsFailureForReplay() {
    var p = new RecruitmentEventPublisher(
      new CandidateNotificationObserver(),
      new RecruiterNotificationObserver()
    );
    var e = new RecruitmentEvent(
      UUID.randomUUID().toString(),
      "APPLICATION_SUBMITTED",
      "APPLICATION",
      1L,
      0,
      Instant.now(),
      "demo",
      List.of(
        new RecruitmentEvent.Recipient(1L, "CANDIDATE"),
        new RecruitmentEvent.Recipient(2L, "RECRUITER")
      ),
      "Application",
      "Updated",
      "APPLICATION",
      1L
    );
    assertEquals(2, p.publish(e).messages().size());
    RecruitmentObserver broken = x -> {
      throw new IllegalStateException();
    };
    p.subscribe(broken);
    assertThrows(IllegalStateException.class, () -> p.publish(e));
    p.unsubscribe(broken);
    assertEquals(2, p.publish(e).messages().size());
  }

  @Test
  void transitionsCannotSkipOrReopen() {
    var stages = List.of("SUBMITTED", "SCREENING", "INTERVIEW", "OFFERED", "HIRED", "REJECTED", "WITHDRAWN");
    for (int from = 0; from < stages.size(); from++) {
      for (int to = 0; to < stages.size(); to++) {
        String source = stages.get(from), target = stages.get(to);
        boolean recruiterAllowed = from < 4 && (to == from + 1 || target.equals("REJECTED"));
        boolean candidateAllowed = from < 4 && target.equals("WITHDRAWN");
        if (recruiterAllowed) assertDoesNotThrow(() -> Rules.transition(source, target, false));
        else assertThrows(ApiException.class, () -> Rules.transition(source, target, false), source + " -> " + target);
        if (candidateAllowed) assertDoesNotThrow(() -> Rules.transition(source, target, true));
        else assertThrows(ApiException.class, () -> Rules.transition(source, target, true), source + " -> " + target);
      }
    }
    assertDoesNotThrow(() -> Rules.transition("SCREENING", "INTERVIEW", false));
    assertThrows(ApiException.class, () ->
      Rules.transition("SUBMITTED", "HIRED", false)
    );
    for (String status : List.of("HIRED", "REJECTED", "WITHDRAWN"))
      assertThrows(ApiException.class, () ->
        Rules.transition(status, "WITHDRAWN", true)
      );
    assertDoesNotThrow(() -> Rules.transition("OFFERED", "WITHDRAWN", true));
  }

  @Test
  void relativeAndUnsafeLinksAreValidationErrors() {
    for (String value : List.of(
      "company.example",
      "/path",
      "javascript:alert(1)",
      "https://user:pass@example.com"
    ))
      assertEquals(
        400,
        assertThrows(ApiException.class, () -> Rules.url(value)).status
      );
    assertDoesNotThrow(() -> Rules.url("https://example.com/team"));
  }
}
