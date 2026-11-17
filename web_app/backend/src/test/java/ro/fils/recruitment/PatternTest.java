package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import ro.fils.recruitment.applications.*;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.jobs.*;
import ro.fils.recruitment.notifications.*;

class PatternTest {

  @Test
  void builderProducesDraftAndCannotBeReused() {
    var b = new JobPostingBuilder(1L, 2L).title("Java developer");
    var j = b.build();
    assertEquals("DRAFT", j.status);
    assertEquals(1L, j.companyId);
    assertThrows(IllegalStateException.class, b::build);
  }

  @Test
  void publicationRequiresFieldsAndFutureDeadline() {
    var j = new JobPostingBuilder(1L, 2L).title("Developer").build();
    assertThrows(RuntimeException.class, () -> j.publish(Instant.now()));
  }

  @Test
  void sortingStrategiesAreInterchangeable() {
    var a = new JobPosting();
    a.id = 1L;
    a.publishedAt = Instant.parse("2026-01-01T00:00:00Z");
    a.deadline = Instant.parse("2026-12-01T00:00:00Z");
    var b = new JobPosting();
    b.id = 2L;
    b.publishedAt = a.publishedAt.plusSeconds(60);
    b.deadline = a.deadline.plusSeconds(60);
    var input = new ArrayList<>(List.of(a, b));
    assertEquals(b, new NewestFirstSortStrategy().sort(input).getFirst());
    assertEquals(a, new DeadlineSoonestSortStrategy().sort(input).getFirst());
    assertEquals(a, input.getFirst());
  }

  @Test
  void deadlineIsExclusive() {
    var j = new JobPosting();
    j.status = "PUBLISHED";
    j.deadline = Instant.now();
    assertTrue(j.isAvailable(j.deadline.minusNanos(1)));
    assertFalse(j.isAvailable(j.deadline));
  }

  @Test
  void chainStopsBeforeLaterHandler() {
    var first = new ProfileCompleteHandler();
    boolean[] called = { false };
    first.setNext(
      new ApplicationValidationHandler() {
        protected void check(ApplicationSubmissionContext c) {
          called[0] = true;
        }
      }
    );
    assertThrows(RuntimeException.class, () ->
      first.handle(
        new ApplicationSubmissionContext(
          new CandidateProfile(),
          new JobPosting(),
          null,
          Instant.now()
        )
      )
    );
    assertFalse(called[0]);
  }

  @Test
  void terminalStatesCannotChange() {
    for (var s : List.of("HIRED", "REJECTED", "WITHDRAWN"))
      assertFalse(JobApplication.allowed(s, "SCREENING"));
    assertTrue(JobApplication.allowed("SCREENING", "INTERVIEW"));
    assertFalse(JobApplication.allowed("SUBMITTED", "HIRED"));
  }

  @Test
  void observerFailureDoesNotStopOtherSubscribers() {
    var p = new RecruitmentEventPublisher();
    int[] calls = { 0 };
    RecruitmentObserver good = e -> calls[0]++;
    p.subscribe(e -> {
      throw new IllegalStateException();
    });
    p.subscribe(good);
    p.subscribe(good);
    p.publish(null);
    assertEquals(1, calls[0]);
    p.unsubscribe(good);
    p.publish(null);
    assertEquals(1, calls[0]);
  }
}
