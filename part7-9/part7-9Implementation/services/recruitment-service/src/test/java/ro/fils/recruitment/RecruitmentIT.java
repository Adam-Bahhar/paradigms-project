package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.applications.ApplicationService;
import ro.fils.recruitment.candidates.CandidateService;
import ro.fils.recruitment.company.CompanyService;
import ro.fils.recruitment.interviews.InterviewService;
import ro.fils.recruitment.jobs.JobService;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.*;

@SpringBootTest(properties = { "app.workers-enabled=false", "app.demo=false" })
@AutoConfigureMockMvc
@Transactional
class RecruitmentIT {

  @Autowired
  UserAccountRepository users;

  @Autowired
  JobPostingRepository jobs;

  @Autowired
  OutboxEventRepository outbox;

  @Autowired
  CompanyService companies;

  @Autowired
  CandidateService profiles;

  @Autowired
  JobService postings;

  @Autowired
  ApplicationService applications;

  @Autowired
  InterviewService interviews;

  @Autowired
  MockMvc http;

  UserAccount user(String role) {
    var u = new UserAccount();
    u.email = UUID.randomUUID() + "@example.com";
    u.name = "Emma Wilson";
    u.role = role;
    u.passwordHash = "not-a-login-fixture";
    return users.saveAndFlush(u);
  }

  JobPosting job(UserAccount recruiter) {
    companies.create(
      recruiter,
      new CompanyService.Values(
        "Northstar Labs",
        "Platform software",
        "Bucharest",
        "https://example.com",
        0
      )
    );
    recruiter.companyId = users.findById(recruiter.id).orElseThrow().companyId;
    var j = postings.createDraft(
      recruiter,
      new JobService.Values(
        "Java Developer",
        "Develop reliable services",
        "Java and SQL",
        "Bucharest",
        "FULL_TIME",
        Instant.now().plusSeconds(86400),
        new BigDecimal("2500"),
        new BigDecimal("3500"),
        0
      )
    );
    return postings.action(recruiter, j.id, j.version, "publish");
  }

  void profile(UserAccount u) throws Exception {
    profiles.update(
      u,
      new CandidateService.Profile(
        u.name,
        "Java developer with SQL experience",
        "Java, SQL",
        "Computer Science",
        "Two years of backend work",
        u.version
      )
    );
    try (var pdf = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
      pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
      pdf.save(bytes);
      profiles.upload(
        u,
        new MockMultipartFile(
          "file",
          "emma.pdf",
          "application/pdf",
          bytes.toByteArray()
        )
      );
    }
  }

  @Test
  void workflowPersistsSnapshotAndPrivateFeedbackBoundary() throws Exception {
    var recruiter = user("RECRUITER");
    var candidate = user("CANDIDATE");
    var j = job(recruiter);
    profile(candidate);
    var a = applications.submit(
      candidate,
      j.id,
      new ApplicationService.Submit("I work with Java and SQL.")
    );
    Long submittedCv = a.cvId;
    var original = a.profileSnapshot;
    profiles.update(
      candidate,
      new CandidateService.Profile(
        "Emma Wilson",
        "Updated profile",
        "Angular",
        "Degree",
        "Experience",
        candidate.version
      )
    );
    assertEquals(original, applications.get(a.id).profileSnapshot);
    assertEquals(submittedCv, applications.get(a.id).cvId);
    assertThrows(ApiException.class, () ->
      applications.submit(
        candidate,
        j.id,
        new ApplicationService.Submit("Again")
      )
    );
    a = applications.change(
      recruiter,
      a.id,
      new ApplicationService.Change("SCREENING", null, a.version)
    );
    a = applications.change(
      recruiter,
      a.id,
      new ApplicationService.Change("INTERVIEW", null, a.version)
    );
    var i = interviews.create(
      recruiter,
      a.id,
      new InterviewService.Values(
        Instant.now().plusSeconds(3600),
        Instant.now().plusSeconds(7200),
        "Europe/Bucharest",
        "ONLINE",
        "https://meet.example.com/java",
        0
      )
    );
    assertFalse(interviews.view(candidate, i).containsKey("feedback"));
    assertTrue(interviews.view(recruiter, i).containsKey("feedback"));
    Long appId = a.id;
    long version = a.version;
    assertThrows(ApiException.class, () ->
      applications.change(
        recruiter,
        appId,
        new ApplicationService.Change("OFFERED", null, version)
      )
    );
    a = applications.change(
      candidate,
      a.id,
      new ApplicationService.Change(
        "WITHDRAWN",
        "Accepted another role",
        a.version
      )
    );
    assertEquals("CANCELLED", interviews.get(i.id).status);
    assertEquals("WITHDRAWN", a.status);
    assertTrue(outbox.count() >= 5);
  }

  @Test
  void roleAndCompanyBoundaries() {
    var r = user("RECRUITER");
    var j = job(r);
    var outsider = user("RECRUITER");
    assertEquals(
      404,
      assertThrows(ApiException.class, () ->
        postings.action(outsider, j.id, j.version, "close")
      ).status
    );
    assertEquals(
      403,
      assertThrows(ApiException.class, () ->
        postings.createDraft(
          user("CANDIDATE"),
          new JobService.Values(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            0
          )
        )
      ).status
    );
  }

  @Test
  void malformedTypesCsrfAndAnonymousAccess() throws Exception {
    http
      .perform(get("/api/candidate/profile"))
      .andExpect(status().isUnauthorized());
    http
      .perform(
        post("/api/auth/login")
          .contentType("application/json")
          .content("{\"email\":\"emma@example.com\",\"password\":123}")
      )
      .andExpect(status().isForbidden());
    http
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType("application/json")
          .content("{\"email\":\"emma@example.com\",\"password\":123}")
      )
      .andExpect(status().isBadRequest());
  }

  @Test
  void snapshotColumnAccommodatesMultibyteProfile() throws Exception {
    var recruiter = user("RECRUITER");
    var j = job(recruiter);
    var c = user("CANDIDATE");
    profile(c);
    String text = "語".repeat(15000);
    profiles.update(
      c,
      new CandidateService.Profile(c.name, text, text, text, text, c.version)
    );
    var app = applications.submit(
      c,
      j.id,
      new ApplicationService.Submit("Relevant experience")
    );
    assertTrue(
      app.profileSnapshot
        .getBytes(java.nio.charset.StandardCharsets.UTF_8)
        .length > 65535
    );
    assertEquals(app.profileSnapshot, applications.get(app.id).profileSnapshot);
  }
  @Autowired ro.fils.recruitment.interviews.ReminderWorker reminderWorker;
  @Autowired ReminderRecordRepository reminderRecords;
  @Test void reminderKeysPersistAcrossScansAndScheduleVersions() throws Exception {
    var recruiter=user("RECRUITER");var candidate=user("CANDIDATE");var posting=job(recruiter);profile(candidate);
    var app=applications.submit(candidate,posting.id,new ApplicationService.Submit("Java service experience."));
    app=applications.change(recruiter,app.id,new ApplicationService.Change("SCREENING",null,app.version));
    app=applications.change(recruiter,app.id,new ApplicationService.Change("INTERVIEW",null,app.version));
    var start=Instant.now().plusSeconds(6*3600);
    var meeting=interviews.create(recruiter,app.id,new InterviewService.Values(start,start.plusSeconds(3600),"UTC","ONLINE","https://meet.example.com/reminder",0));
    long before=reminderRecords.count();reminderWorker.check(meeting.id);reminderWorker.check(meeting.id);
    assertEquals(before+1,reminderRecords.count());
    meeting=interviews.update(recruiter,meeting.id,new InterviewService.Values(start.plusSeconds(3600),start.plusSeconds(7200),"UTC","ONLINE","https://meet.example.com/reminder",meeting.version));
    reminderWorker.check(meeting.id);assertEquals(before+2,reminderRecords.count());
    interviews.action(recruiter,meeting.id,new InterviewService.Action("CANCEL",null,meeting.version));
    reminderWorker.check(meeting.id);assertEquals(before+2,reminderRecords.count());
  }

}
