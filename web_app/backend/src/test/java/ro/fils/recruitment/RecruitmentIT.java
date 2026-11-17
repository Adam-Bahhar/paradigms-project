package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ro.fils.recruitment.applications.*;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.company.*;
import ro.fils.recruitment.identity.*;
import ro.fils.recruitment.interviews.*;
import ro.fils.recruitment.jobs.*;
import ro.fils.recruitment.notifications.*;

/** Real MySQL integration tests. Never clean or truncate a shared database. */
@SpringBootTest(
  properties = {
    "app.reminders-enabled=false",
    "app.cv-storage=target/test-cvs",
  }
)
class RecruitmentIT {

  @Autowired
  IdentityService identity;

  @Autowired
  CompanyService companies;

  @Autowired
  CandidateService candidates;

  @Autowired
  JobService jobs;

  @Autowired
  ApplicationService applications;

  @Autowired
  InterviewService interviews;

  @Autowired
  NotificationService notes;

  @Autowired
  RecruitmentEventPublisher publisher;

  @Autowired
  InterviewReminderWorker reminders;

  @Autowired
  JdbcTemplate sql;

  @Autowired
  PlatformTransactionManager transactions;

  String recruiter, candidate, outsider;
  Long jobId, appId, companyId, interviewId;
  Map<String, Object> job;

  @BeforeEach
  void fixture() throws Exception {
    String database = sql.queryForObject("select database()", String.class);
    assertEquals(
      "recruitment_platform_test",
      database,
      "Integration tests require the project-only test schema"
    );
    String tag = UUID.randomUUID().toString();
    recruiter = "r-" + tag + "@example.test";
    candidate = "c-" + tag + "@example.test";
    outsider = "o-" + tag + "@example.test";
    register(recruiter, "RECRUITER");
    as(recruiter);
    var c = companies.create(Map.of("name", "Fixture company"));
    companyId = ((Number) ((Map<?, ?>) c.get("company")).get("id")).longValue();
    job = cast(jobs.createDraft(jobInput()));
    jobId = id(job);
    job = cast(jobs.publish(jobId, Map.of("version", job.get("version"))));
    register(candidate, "CANDIDATE");
    as(candidate);
    candidates.updateProfile(
      Map.of("summary", "A test profile", "skills", "Java")
    );
    candidates.uploadCv(pdf());
    register(outsider, "RECRUITER");
    as(outsider);
    companies.create(Map.of("name", "Other company"));
    as(candidate);
  }

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  static Map<String, Object> cast(Object o) {
    return (Map<String, Object>) o;
  }

  static Long id(Map<String, Object> m) {
    return ((Number) m.get("id")).longValue();
  }

  void as(String email) {
    SecurityContextHolder.getContext().setAuthentication(
      new UsernamePasswordAuthenticationToken(email, "", List.of())
    );
  }

  void register(String email, String role) {
    identity.register(
      Map.of(
        "name",
        "Fixture User",
        "email",
        email,
        "password",
        "FixturePass2026!",
        "role",
        role
      )
    );
  }

  Map<String, Object> jobInput() {
    return Map.of(
      "title",
      "Developer",
      "description",
      "Build software",
      "requirements",
      "Java",
      "location",
      "Bucharest",
      "employmentType",
      "FULL_TIME",
      "deadline",
      Instant.now().plus(Duration.ofDays(5)).toString()
    );
  }

  MockMultipartFile pdf() throws Exception {
    try (
      var d = new org.apache.pdfbox.pdmodel.PDDocument();
      var out = new java.io.ByteArrayOutputStream()
    ) {
      d.addPage(new org.apache.pdfbox.pdmodel.PDPage());
      d.save(out);
      return new MockMultipartFile(
        "file",
        "fixture.pdf",
        "application/pdf",
        out.toByteArray()
      );
    }
  }

  Map<String, Object> apply() {
    as(candidate);
    var a = cast(applications.submit(jobId, Map.of()));
    appId = id(a);
    return a;
  }

  Map<String, Object> advance(String target) {
    as(recruiter);
    var a = applications.detail(appId);
    return cast(
      applications.changeStatus(
        appId,
        Map.of("target", target, "version", a.get("version"))
      )
    );
  }

  Map<String, Object> schedule() {
    if (appId == null) apply();
    advance("SCREENING");
    advance("INTERVIEW");
    return scheduleExisting();
  }

  Map<String, Object> scheduleExisting() {
    as(recruiter);
    var i = cast(
      interviews.schedule(
        appId,
        interviewInput(Instant.now().plus(Duration.ofHours(2)))
      )
    );
    interviewId = id(i);
    return i;
  }

  Map<String, Object> interviewInput(Instant start) {
    return Map.of(
      "startAt",
      start.toString(),
      "endAt",
      start.plusSeconds(2700).toString(),
      "displayZone",
      "Europe/Bucharest",
      "mode",
      "ONLINE",
      "meetingDetails",
      "https://example.test/meeting"
    );
  }

  long count(String table, String key, Long value) {
    return sql.queryForObject(
      "select count(*) from " + table + " where " + key + "=?",
      Long.class,
      value
    );
  }

  @Test
  void submissionSnapshotDuplicateAndPrivateCv() throws Exception {
    var a = apply();
    Long cv = id((Map<String, Object>) a.get("submittedCv"));
    candidates.updateProfile(Map.of("summary", "New profile"));
    candidates.uploadCv(pdf());
    var old = applications.detail(appId);
    assertEquals(
      "A test profile",
      ((Map<?, ?>) old.get("submittedProfile")).get("summary")
    );
    assertEquals(cv, id((Map<String, Object>) old.get("submittedCv")));
    assertThrows(RuntimeException.class, () ->
      applications.submit(jobId, Map.of())
    );
    as(outsider);
    assertThrows(RuntimeException.class, () -> applications.detail(appId));
    assertThrows(RuntimeException.class, () -> candidates.downloadCv(cv));
    as(recruiter);
    assertNotNull(candidates.downloadCv(cv));
    assertEquals(
      1,
      count("application_status_history", "application_id", appId)
    );
  }

  @Test
  void publicationSortingAndExpiredAvailability() {
    as(recruiter);
    var input = new HashMap<>(jobInput());
    input.put("deadline", Instant.now().plus(Duration.ofDays(2)).toString());
    var second = cast(jobs.createDraft(input));
    jobs.publish(id(second), Map.of("version", second.get("version")));
    var newest = jobs.search(null, null, null, "NEWEST").stream()
      .filter(j -> Set.of(jobId, id(second)).contains(j.get("id"))).toList();
    assertEquals(id(second), newest.getFirst().get("id"));
    var deadlines = jobs.search(null, null, null, "DEADLINE").stream()
      .filter(j -> Set.of(jobId, id(second)).contains(j.get("id"))).toList();
    assertEquals(id(second), deadlines.getFirst().get("id"));
    sql.update(
      "update job_postings set deadline=? where id=?",
      java.sql.Timestamp.from(Instant.now().minusSeconds(1)),
      jobId
    );
    as(candidate);
    assertThrows(RuntimeException.class, () ->
      applications.submit(jobId, Map.of())
    );
  }

  @Test
  void staleAndInvalidTransitionsLeaveNoHistory() {
    apply();
    var screened = advance("SCREENING");
    as(recruiter);
    long before = count("application_status_history", "application_id", appId);
    assertThrows(RuntimeException.class, () ->
      applications.changeStatus(
        appId,
        Map.of("target", "HIRED", "version", screened.get("version"))
      )
    );
    assertThrows(RuntimeException.class, () ->
      applications.changeStatus(
        appId,
        Map.of("target", "INTERVIEW", "version", 0)
      )
    );
    assertEquals(
      before,
      count("application_status_history", "application_id", appId)
    );
  }

  @Test
  void transactionRollbackEmitsNoNotification() {
    apply();
    as(recruiter);
    long history = count("application_status_history", "application_id", appId);
    long before = sql.queryForObject(
      "select count(*) from notifications",
      Long.class
    );
    new TransactionTemplate(transactions).execute(s -> {
      var a = applications.detail(appId);
      applications.changeStatus(
        appId,
        Map.of("target", "SCREENING", "version", a.get("version"))
      );
      s.setRollbackOnly();
      return null;
    });
    assertEquals("SUBMITTED", applications.detail(appId).get("status"));
    assertEquals(
      history,
      count("application_status_history", "application_id", appId)
    );
    assertEquals(
      before,
      sql.queryForObject("select count(*) from notifications", Long.class)
    );
  }

  @Test
  void observerFailureIsIsolatedFromSuccessfulCommit() {
    RecruitmentObserver broken = e -> {
      throw new IllegalStateException("Injected failure");
    };
    publisher.subscribe(broken);
    try {
      apply();
      assertNotNull(applications.detail(appId));
      as(recruiter);
      assertTrue(notes.unreadCount() > 0);
    } finally {
      publisher.unsubscribe(broken);
    }
  }

  @Test
  void interviewValidationPrivacyRescheduleAndTerminalCancellation() {
    apply();
    as(recruiter);
    assertThrows(RuntimeException.class, () ->
      interviews.schedule(
        appId,
        interviewInput(Instant.now().plusSeconds(3600))
      )
    );
    var i = schedule();
    as(candidate);
    assertFalse(
      cast(interviews.detail(interviewId)).containsKey("privateFeedback")
    );
    as(recruiter);
    var update = new HashMap<>(
      interviewInput(Instant.now().plusSeconds(10800))
    );
    update.put("version", i.get("version"));
    var changed = cast(interviews.reschedule(interviewId, update));
    assertEquals(2L, changed.get("scheduleVersion"));
    assertThrows(RuntimeException.class, () ->
      interviews.reschedule(interviewId, update)
    );
    assertThrows(RuntimeException.class, () -> advance("OFFERED"));
    as(candidate);
    var a = applications.detail(appId);
    applications.withdraw(appId, Map.of("version", a.get("version")));
    assertEquals(
      "CANCELLED",
      cast(interviews.detail(interviewId)).get("status")
    );
    assertThrows(RuntimeException.class, () ->
      applications.submit(jobId, Map.of())
    );
  }

  @Test
  void completedInterviewFeedbackAndHiring() {
    schedule();
    as(recruiter);
    sql.update(
      "update interviews set start_at=? where id=?",
      java.sql.Timestamp.from(Instant.now().minusSeconds(60)),
      interviewId
    );
    var i = cast(interviews.detail(interviewId));
    interviews.action(
      interviewId,
      Map.of("version", i.get("version"), "feedback", "Private feedback"),
      "complete"
    );
    as(candidate);
    assertFalse(
      cast(interviews.detail(interviewId)).containsKey("privateFeedback")
    );
    advance("OFFERED");
    var hired = advance("HIRED");
    assertEquals("HIRED", hired.get("status"));
    as(candidate);
    assertThrows(RuntimeException.class, () ->
      applications.withdraw(appId, Map.of("version", hired.get("version")))
    );
  }

  @Test
  void remindersAreBoundedDeduplicatedAndScheduleVersioned() {
    schedule();
    Instant now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    sql.update(
      "update interviews set start_at=?,end_at=? where id=?",
      java.sql.Timestamp.from(now.plus(Duration.ofHours(24))),
      java.sql.Timestamp.from(now.plus(Duration.ofHours(25))),
      interviewId
    );
    long before = count("notifications", "target_id", interviewId);
    reminders.createReminderOnce(interviewId, now);
    reminders.createReminderOnce(interviewId, now);
    assertEquals(before + 1, count("notifications", "target_id", interviewId));
    sql.update(
      "update interviews set schedule_version=schedule_version+1,start_at=? where id=?",
      java.sql.Timestamp.from(now.plusSeconds(3600)),
      interviewId
    );
    reminders.createReminderOnce(interviewId, now);
    assertEquals(before + 2, count("notifications", "target_id", interviewId));
    sql.update(
      "update interviews set schedule_version=schedule_version+1,start_at=? where id=?",
      java.sql.Timestamp.from(now.plus(Duration.ofHours(24)).plusSeconds(1)),
      interviewId
    );
    reminders.createReminderOnce(interviewId, now);
    assertEquals(before + 2, count("notifications", "target_id", interviewId));
    sql.update(
      "update interviews set start_at=? where id=?",
      java.sql.Timestamp.from(now),
      interviewId
    );
    reminders.createReminderOnce(interviewId, now);
    assertEquals(before + 2, count("notifications", "target_id", interviewId));
  }

  @Test
  void cancelledAndCompletedInterviewsDoNotRemind() {
    schedule();
    Instant now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    for (String status : List.of("CANCELLED", "COMPLETED")) {
      sql.update(
        "update interviews set status=? where id=?",
        status,
        interviewId
      );
      long before = count("notifications", "target_id", interviewId);
      reminders.createReminderOnce(interviewId, now);
      assertEquals(before, count("notifications", "target_id", interviewId));
    }
  }

  @Test
  void invalidPdfAndExactUploadLimit() throws Exception {
    as(candidate);
    assertThrows(RuntimeException.class, () ->
      candidates.uploadCv(
        new MockMultipartFile("file", "x.txt", "text/plain", new byte[] { 1 })
      )
    );
    assertThrows(RuntimeException.class, () ->
      candidates.uploadCv(
        new MockMultipartFile("file", "x.pdf", "application/pdf", new byte[] {
          1,
          2,
          3,
        })
      )
    );
    var small = pdf().getBytes();
    var exact = Arrays.copyOf(small, 5 * 1024 * 1024);
    Arrays.fill(exact, small.length, exact.length, (byte) ' ');
    assertNotNull(
      candidates.uploadCv(
        new MockMultipartFile("file", "large.pdf", "application/pdf", exact)
      )
    );
    assertThrows(RuntimeException.class, () ->
      candidates.uploadCv(
        new MockMultipartFile(
          "file",
          "large.pdf",
          "application/pdf",
          Arrays.copyOf(exact, exact.length + 1)
        )
      )
    );
  }

  @Test
  void concurrentDuplicateSubmissionCreatesOnlyOneApplication()
    throws Exception {
    var pool = Executors.newFixedThreadPool(2);
    try {
      var gate = new CountDownLatch(1);
      Callable<Boolean> task = () -> {
        as(candidate);
        gate.await();
        try {
          applications.submit(jobId, Map.of());
          return true;
        } catch (RuntimeException e) {
          return false;
        } finally {
          SecurityContextHolder.clearContext();
        }
      };
      var a = pool.submit(task);
      var b = pool.submit(task);
      gate.countDown();
      assertNotEquals(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
      assertEquals(1, count("applications", "job_id", jobId));
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void scheduleRacingRejectionLeavesNoScheduledInterview() throws Exception {
    apply();
    advance("SCREENING");
    advance("INTERVIEW");
    var a = applications.detail(appId);
    var pool = Executors.newFixedThreadPool(2);
    var gate = new CountDownLatch(1);
    try {
      var scheduled = pool.submit(() -> {
        as(recruiter);
        gate.await();
        try {
          interviews.schedule(
            appId,
            interviewInput(Instant.now().plusSeconds(7200))
          );
        } catch (RuntimeException ignored) {}
        return true;
      });
      var rejected = pool.submit(() -> {
        as(recruiter);
        gate.await();
        try {
          applications.changeStatus(
            appId,
            Map.of("target", "REJECTED", "version", a.get("version"))
          );
        } catch (RuntimeException ignored) {}
        return true;
      });
      gate.countDown();
      scheduled.get(20, TimeUnit.SECONDS);
      rejected.get(20, TimeUnit.SECONDS);
      as(recruiter);
      var current = applications.detail(appId);
      if (!"REJECTED".equals(current.get("status"))) applications.changeStatus(
        appId,
        Map.of("target", "REJECTED", "version", current.get("version"))
      );
      assertEquals(
        0,
        sql.queryForObject(
          "select count(*) from interviews where application_id=? and status='SCHEDULED'",
          Long.class,
          appId
        )
      );
    } finally {
      pool.shutdownNow();
    }
  }
}
