package ro.fils.recruitment.jobs;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.*;

@Service
public class JobService {

  public record Values(
    @Size(max = 160) String title,
    @Size(max = 16000) String description,
    @Size(max = 16000) String requirements,
    @Size(max = 160) String location,
    @Pattern(regexp = "FULL_TIME|PART_TIME|INTERNSHIP|CONTRACT")
    String employmentType,
    Instant deadline,
    @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal salaryMin,
    @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal salaryMax,
    long version
  ) {}

  private final JobPostingRepository jobs;
  private final CompanyRepository companies;
  private final Clock clock;

  public JobService(JobPostingRepository j, CompanyRepository c, Clock k) {
    jobs = j;
    companies = c;
    clock = k;
  }

  public boolean available(JobPosting j) {
    return (
      "PUBLISHED".equals(j.status) &&
      j.deadline != null &&
      clock.instant().isBefore(j.deadline)
    );
  }

  public JobPosting get(Long id) {
    return jobs.findById(id).orElseThrow(ApiException::missing);
  }

  public void salary(Values v) {
    if (
      (v.salaryMin() == null) != (v.salaryMax() == null)
    ) throw ApiException.bad("Provide both salary limits or leave both empty.");
    if (
      v.salaryMin() != null && v.salaryMin().compareTo(v.salaryMax()) > 0
    ) throw ApiException.bad("Minimum salary cannot exceed maximum salary.");
  }

  @Transactional
  public JobPosting createDraft(UserAccount actor, Values v) {
    Rules.role(actor, "RECRUITER");
    if (actor.companyId == null) throw ApiException.conflict(
      "Create or join a company first."
    );
    salary(v);
    return jobs.save(
      new JobPostingBuilder(actor.companyId, actor.id)
        .title(v.title())
        .description(v.description())
        .requirements(v.requirements())
        .location(v.location())
        .employmentType(v.employmentType())
        .deadline(v.deadline())
        .salaryRange(v.salaryMin(), v.salaryMax())
        .build()
    );
  }

  @Transactional
  public JobPosting update(UserAccount actor, Long id, Values v) {
    var j = jobs.lockById(id).orElseThrow(ApiException::missing);
    Rules.company(actor, j.companyId);
    Rules.version(j, v.version());
    if ("CLOSED".equals(j.status)) throw ApiException.conflict(
      "Closed jobs cannot be edited."
    );
    salary(v);
    j.title = v.title();
    j.description = v.description();
    j.requirements = v.requirements();
    j.location = v.location();
    j.employmentType = v.employmentType();
    j.deadline = v.deadline();
    j.salaryMin = v.salaryMin();
    j.salaryMax = v.salaryMax();
    if ("PUBLISHED".equals(j.status)) validatePublication(j);
    return jobs.saveAndFlush(j);
  }

  public void validatePublication(JobPosting j) {
    if (
      Rules.blank(j.title) ||
      Rules.blank(j.description) ||
      Rules.blank(j.requirements) ||
      Rules.blank(j.location) ||
      Rules.blank(j.employmentType) ||
      j.deadline == null ||
      !clock.instant().isBefore(j.deadline)
    ) throw ApiException.bad(
      "Publication needs title, description, requirements, location, employment type and a future deadline."
    );
  }

  @Transactional
  public JobPosting action(
    UserAccount actor,
    Long id,
    long version,
    String action
  ) {
    var j = jobs.lockById(id).orElseThrow(ApiException::missing);
    Rules.company(actor, j.companyId);
    Rules.version(j, version);
    if ("publish".equals(action)) {
      if (!"DRAFT".equals(j.status)) throw ApiException.conflict(
        "Only a draft can be published."
      );
      validatePublication(j);
      j.status = "PUBLISHED";
      j.publishedAt = clock.instant();
    } else {
      if ("CLOSED".equals(j.status)) throw ApiException.conflict(
        "This job is already closed."
      );
      j.status = "CLOSED";
    }
    return jobs.saveAndFlush(j);
  }

  public List<JobPosting> search(
    String keyword,
    String location,
    String type,
    String sort
  ) {
    String k = keyword.toLowerCase(Locale.ROOT),
      l = location.toLowerCase(Locale.ROOT);
    var filtered = jobs
      .findAll()
      .stream()
      .filter(this::available)
      .filter(j ->
        (j.title + " " + j.description + " " + j.requirements)
          .toLowerCase(Locale.ROOT)
          .contains(k)
      )
      .filter(j -> j.location.toLowerCase(Locale.ROOT).contains(l))
      .filter(j -> type.isBlank() || type.equals(j.employmentType))
      .toList();
    JobSortStrategy strategy = switch (sort) {
      case "NEWEST" -> new NewestFirstSortStrategy();
      case "DEADLINE" -> new DeadlineSoonestSortStrategy();
      default -> throw ApiException.bad("Choose NEWEST or DEADLINE sorting.");
    };
    return strategy.sort(filtered);
  }

  public Map<String, Object> view(JobPosting j) {
    var m = new LinkedHashMap<String, Object>();
    m.put("id", j.id);
    m.put("version", j.version);
    m.put("companyId", j.companyId);
    m.put(
      "companyName",
      companies
        .findById(j.companyId)
        .map(c -> c.name)
        .orElse("Company")
    );
    m.put("title", j.title);
    m.put("description", j.description);
    m.put("requirements", j.requirements);
    m.put("location", j.location);
    m.put("employmentType", j.employmentType);
    m.put("deadline", j.deadline);
    m.put("publishedAt", j.publishedAt);
    m.put("status", j.status);
    m.put("available", available(j));
    m.put("salaryMin", j.salaryMin);
    m.put("salaryMax", j.salaryMax);
    m.put("salaryCurrency", "EUR");
    m.put("salaryPeriod", "MONTH_GROSS");
    return m;
  }
}
