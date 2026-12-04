package ro.fils.recruitment.demo;

import com.fasterxml.jackson.databind.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.applications.ApplicationService;
import ro.fils.recruitment.candidates.CandidateService;
import ro.fils.recruitment.company.CompanyService;
import ro.fils.recruitment.events.EventService;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.Rules;

@Service
public class DemoSeed {

  private final JdbcTemplate db;
  private final ObjectMapper json;
  private final PasswordEncoder passwords;
  private final UserAccountRepository users;
  private final CompanyRepository companies;
  private final JobPostingRepository jobs;
  private final JobApplicationRepository applications;
  private final StatusHistoryRepository history;
  private final InterviewRepository interviews;
  private final CvDocumentRepository cvs;
  private final CandidateService profiles;
  private final EventService events;
  private final Clock clock;

  public DemoSeed(
    JdbcTemplate d,
    ObjectMapper m,
    PasswordEncoder p,
    UserAccountRepository u,
    CompanyRepository c,
    JobPostingRepository j,
    JobApplicationRepository a,
    StatusHistoryRepository h,
    InterviewRepository i,
    CvDocumentRepository cv,
    CandidateService ps,
    EventService e,
    Clock k
  ) {
    db = d;
    json = m;
    passwords = p;
    users = u;
    companies = c;
    jobs = j;
    applications = a;
    history = h;
    interviews = i;
    cvs = cv;
    profiles = ps;
    events = e;
    clock = k;
  }

  private String text(JsonNode n, String key) {
    return n.path(key).isNull() ? null : n.path(key).asText();
  }

  @Transactional
  public void seed() throws Exception {
    if (
      db.queryForObject(
        "SELECT COUNT(*) FROM demo_seed WHERE version=1",
        Integer.class
      ) > 0
    ) return;
    if (users.count() > 0) throw new IllegalStateException(
      "Demo seeding requires a new database; existing data is not overwritten."
    );
    var source = json.readTree(
      new ClassPathResource("demo-data.json").getInputStream()
    );
    Instant anchor = clock.instant();
    var cs = new ArrayList<Company>();
    for (var v : source.path("companies")) {
      var c = new Company();
      c.name = text(v, "name");
      c.description = text(v, "description");
      c.location = text(v, "location");
      c.website = text(v, "website");
      c.joinCodeHash = CompanyService.hash(text(v, "code"));
      Rules.url(c.website);
      cs.add(companies.saveAndFlush(c));
    }
    var recruiters = new ArrayList<UserAccount>();
    String password = text(source, "password");
    for (var v : source.path("recruiters")) {
      var u = new UserAccount();
      u.name = text(v, "name");
      u.email = text(v, "email");
      u.passwordHash = passwords.encode(password);
      u.role = "RECRUITER";
      u.companyId = v.path("company").isNull()
        ? null
        : cs.get(v.path("company").asInt()).id;
      recruiters.add(users.saveAndFlush(u));
    }
    var candidates = new ArrayList<UserAccount>();
    for (var v : source.path("candidates")) {
      var u = new UserAccount();
      u.name = text(v, "name");
      u.email = text(v, "email");
      u.passwordHash = passwords.encode(password);
      u.role = "CANDIDATE";
      u.summary = text(v, "summary");
      u.skills = text(v, "skills");
      u.education = text(v, "education");
      u.experience = text(v, "experience");
      users.saveAndFlush(u);
      uploadCv(u);
      var cv=cvs.findById(u.cvId).orElseThrow();
      cv.uploadedAt=anchor.minusSeconds(30L*86400);
      cvs.saveAndFlush(cv);
      candidates.add(u);
    }
    var js = new ArrayList<JobPosting>();
    int index = 0;
    for (var v : source.path("jobs")) {
      var c = cs.get(v.path("company").asInt());
      var j = new JobPosting();
      j.companyId = c.id;
      j.authorId = recruiters
        .stream()
        .filter(u -> c.id.equals(u.companyId))
        .findFirst()
        .orElseThrow()
        .id;
      j.title = text(v, "title");
      j.description = text(v, "description");
      j.requirements = text(v, "requirements");
      j.location = text(v, "location");
      j.employmentType = text(v, "employmentType");
      j.status = text(v, "status");
      j.deadline = anchor.plusSeconds((30L + index) * 86400);
      j.publishedAt = "DRAFT".equals(j.status)
        ? null
        : anchor.minusSeconds((35L - index) * 86400);
      j.salaryMin = v.path("salaryMin").isNull()
        ? null
        : v.path("salaryMin").decimalValue();
      j.salaryMax = v.path("salaryMax").isNull()
        ? null
        : v.path("salaryMax").decimalValue();
      js.add(jobs.saveAndFlush(j));
      index++;
    }
    var apps = new ArrayList<JobApplication>();
    index = 0;
    for (var v : source.path("applications")) {
      var u = candidates.get(v.path("candidate").asInt());
      var j = js.get(v.path("job").asInt());
      var a = new JobApplication();
      a.candidateId = u.id;
      a.jobId = j.id;
      a.cvId = u.cvId;
      a.profileSnapshot = json.writeValueAsString(profiles.view(u));
      a.coverLetter = text(v, "coverLetter");
      String finalStatus = text(v, "status");
      a.status = finalStatus;
      a.submittedAt = anchor.minusSeconds((22L - index) * 86400);
      applications.saveAndFlush(a);
      String previous = null;
      List<String> stages = new ArrayList<>(List.of("SUBMITTED"));
      if (!"SUBMITTED".equals(finalStatus)) {
        if (Set.of("REJECTED", "WITHDRAWN").contains(finalStatus)) {
          stages.add("SCREENING");
          if(index==3) stages.add("INTERVIEW");
          stages.add(finalStatus);
        } else {
          for (String stage : List.of(
            "SCREENING",
            "INTERVIEW",
            "OFFERED",
            "HIRED"
          )) {
            stages.add(stage);
            if (stage.equals(finalStatus)) break;
          }
        }
      }
      int step = 0;
      Instant lastHistory=a.submittedAt;
      for (String stage : stages) {
        if (previous != null) Rules.transition(
          previous,
          stage,
          "WITHDRAWN".equals(stage)
        );
        var h = new StatusHistory();
        h.applicationId = a.id;
        h.fromStatus = previous;
        h.toStatus = stage;
        h.actorId =
          "SUBMITTED".equals(stage) || "WITHDRAWN".equals(stage)
            ? u.id
            : j.authorId;
        h.occurredAt = "OFFERED".equals(stage)
          ? anchor.minusSeconds(3 * 86400)
          : "HIRED".equals(stage)
            ? anchor.minusSeconds(86400)
            : a.submittedAt.plusSeconds(step * 7200L);
        lastHistory=h.occurredAt;
        h.reason = stage.equals(finalStatus) ? text(v, "reason") : null;
        history.save(h);
        previous = stage;
        step++;
      }
      events.recordAt(
        "APPLICATION_SUBMITTED",
        "APPLICATION",
        a.id,
        a.version,
        users.findByCompanyId(j.companyId),
        "New application",
        u.name + " applied for " + j.title + ".",
        "APPLICATION",
        a.id,
        a.submittedAt
      );
      if (!"SUBMITTED".equals(a.status)) events.recordAt(
        "APPLICATION_STATUS_CHANGED",
        "APPLICATION",
        a.id,
        a.version,
        List.of(u),
        "Application updated",
        j.title +
          ": your application is now " +
          a.status.toLowerCase(Locale.ROOT) +
          ".",
        "APPLICATION",
        a.id,
        lastHistory
      );
      apps.add(a);
      index++;
    }
    interview(apps.get(0), anchor.plusSeconds(6 * 3600), "SCHEDULED", null);
    interview(apps.get(4), anchor.plusSeconds(2 * 86400), "SCHEDULED", null);
    interview(apps.get(8), anchor.plusSeconds(3 * 86400), "SCHEDULED", null);
    interview(
      apps.get(5),
      anchor.minusSeconds(7 * 86400),
      "COMPLETED",
      "Sofia connected usability evidence to product decisions clearly. Recommend proceeding with the offer."
    );
    interview(apps.get(3), anchor.minusSeconds(10 * 86400), "CANCELLED", null);
    db.update(
      "INSERT INTO demo_seed(version,seeded_at) VALUES(1,?)",
      java.sql.Timestamp.from(anchor)
    );
  }

  private void interview(
    JobApplication a,
    Instant start,
    String status,
    String feedback
  ) {
    var j = jobs.findById(a.jobId).orElseThrow();
    var i = new Interview();
    i.applicationId = a.id;
    i.recruiterId = j.authorId;
    i.startsAt = start;
    i.endsAt = start.plusSeconds(3600);
    i.timeZone = "Europe/Bucharest";
    i.mode = "ONLINE";
    i.details = "https://meet.example.com/recruitment/" + a.id;
    i.status = status;
    i.feedback = feedback;
    interviews.saveAndFlush(i);
    if ("SCHEDULED".equals(status)) events.record(
      "INTERVIEW_SCHEDULED",
      "INTERVIEW",
      i.id,
      i.version,
      List.of(users.findById(a.candidateId).orElseThrow()),
      "Interview scheduled",
      j.title + " — " + ro.fils.recruitment.shared.DisplayTime.format(i.startsAt,i.timeZone) + ".",
      "INTERVIEW",
      i.id
    );
  }

  private void uploadCv(UserAccount u) throws Exception {
    byte[] bytes;
    try (var pdf = new PDDocument(); var out = new ByteArrayOutputStream()) {
      var page = new PDPage();
      pdf.addPage(page);
      try (var stream = new PDPageContentStream(pdf, page)) {
        stream.beginText();
        stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
        stream.setLeading(16);
        stream.newLineAtOffset(45, 750);
        for (String section : List.of(
          u.name,
          "Professional profile",
          u.summary,
          "Skills",
          u.skills,
          "Education",
          u.education,
          "Experience",
          u.experience,
          "Fictional demonstration CV - no real personal data."
        )) {
          for (String line : wrap(section, 85)) {
            stream.showText(line);
            stream.newLine();
          }
          stream.newLine();
        }
        stream.endText();
      }
      pdf.save(out);
      bytes = out.toByteArray();
    }
    profiles.upload(
      u,
      new org.springframework.web.multipart.MultipartFile() {
        public String getName() {
          return "file";
        }

        public String getOriginalFilename() {
          return u.name.replace(' ', '_') + "_CV.pdf";
        }

        public String getContentType() {
          return "application/pdf";
        }

        public boolean isEmpty() {
          return false;
        }

        public long getSize() {
          return bytes.length;
        }

        public byte[] getBytes() {
          return bytes;
        }

        public InputStream getInputStream() {
          return new ByteArrayInputStream(bytes);
        }

        public void transferTo(java.io.File dest) throws IOException {
          java.nio.file.Files.write(dest.toPath(), bytes);
        }
      }
    );
  }

  private List<String> wrap(String text, int width) {
    var lines = new ArrayList<String>();
    String line = "";
    for (String word : text.split(" ")) {
      if (line.length() + word.length() + 1 > width) {
        lines.add(line);
        line = "";
      }
      line += (line.isEmpty() ? "" : " ") + word;
    }
    if (!line.isEmpty()) lines.add(line);
    return lines;
  }
}
