package ro.fils.recruitment.shared;

import java.time.*;
import java.util.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ro.fils.recruitment.company.*;
import ro.fils.recruitment.identity.*;
import ro.fils.recruitment.jobs.*;

/** Opt-in, additive school demonstration. Never deletes data or resets passwords. */
@Component
@Profile("demo")
public class DemoData implements ApplicationRunner {

  private final IdentityService identity;
  private final UserRepository users;
  private final RecruiterProfileRepository recruiters;
  private final CompanyService companies;
  private final JobService jobs;

  public DemoData(
    IdentityService i,
    UserRepository u,
    RecruiterProfileRepository r,
    CompanyService c,
    JobService j
  ) {
    identity = i;
    users = u;
    recruiters = r;
    companies = c;
    jobs = j;
  }

  @Override
  public void run(ApplicationArguments args) {
    try {
      String recruiter = "recruiter@atelier.example.test",
        candidate = "candidate@atelier.example.test",
        colleague = "colleague@atelier.example.test";
      create(recruiter, "Alex Morgan", "RECRUITER");
      create(candidate, "Jamie Taylor", "CANDIDATE");
      create(colleague, "Maria Ionescu", "RECRUITER");
      as(recruiter);
      var user = users.findByEmail(recruiter).orElseThrow();
      var membership = recruiters.findByUserId(user.id).orElseThrow();
      if (membership.companyId == null) {
        var c = companies.create(
          Map.of(
            "name",
            "Northstar Labs",
            "location",
            "Bucharest",
            "description",
            "A small team building thoughtful digital products."
          )
        );
        as(colleague);
        if (identity.recruiter().companyId == null) companies.join(
          (String) c.get("joinCode")
        );
        as(recruiter);
      }
      Long company = identity.attached().companyId;
      var existing = (java.util.List<?>) jobs.own(null);
      if (existing.isEmpty()) {
        add(
          "Junior Java Developer",
          "FULL_TIME",
          "Bucharest",
          14,
          "Build clear, reliable services with Java and Spring Boot.",
          "Java fundamentals, relational databases and curiosity."
        );
        add(
          "Frontend Intern",
          "INTERNSHIP",
          "Remote",
          7,
          "Shape intuitive interfaces with Angular and a thoughtful design system.",
          "HTML, CSS and TypeScript fundamentals."
        );
        add(
          "QA Engineer",
          "FULL_TIME",
          "Bucharest",
          21,
          "Help a small team deliver dependable software.",
          "Attention to detail and an interest in automated testing."
        );
      }
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  private void create(String email, String name, String role) {
    if (users.findByEmail(email).isEmpty()) identity.register(
      Map.of(
        "name",
        name,
        "email",
        email,
        "role",
        role,
        "password",
        "AtelierDemo2026!"
      )
    );
  }

  private void as(String email) {
    SecurityContextHolder.getContext().setAuthentication(
      new UsernamePasswordAuthenticationToken(email, "", List.of())
    );
  }

  private void add(
    String title,
    String type,
    String location,
    int days,
    String description,
    String requirements
  ) {
    var j = (Map<?, ?>) jobs.createDraft(
      Map.of(
        "title",
        title,
        "employmentType",
        type,
        "location",
        location,
        "deadline",
        Instant.now().plus(Duration.ofDays(days)).toString(),
        "description",
        description,
        "requirements",
        requirements
      )
    );
    jobs.publish(
      ((Number) j.get("id")).longValue(),
      Map.of("version", j.get("version"))
    );
  }
}
