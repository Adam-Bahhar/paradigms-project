package ro.fils.recruitment.jobs;

import static ro.fils.recruitment.shared.Rules.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.company.*;
import ro.fils.recruitment.identity.*;

@Service
public class JobService {

  private final JobPostingRepository jobs;
  private final IdentityService identity;
  private final CompanyService companies;
  private final Clock clock;
  private final Map<JobSortOption, JobSortStrategy> strategies;

  public JobService(
    JobPostingRepository j,
    IdentityService i,
    CompanyService c,
    Clock k,
    NewestFirstSortStrategy n,
    DeadlineSoonestSortStrategy d
  ) {
    jobs = j;
    identity = i;
    companies = c;
    clock = k;
    strategies = Map.of(JobSortOption.NEWEST, n, JobSortOption.DEADLINE, d);
  }

  public JobPosting get(Long id) {
    return found(jobs.findById(id));
  }

  public Map<String, Object> dto(JobPosting j) {
    return map(
      "id",
      j.id,
      "company",
      companies.dto(companies.get(j.companyId)),
      "title",
      j.title,
      "description",
      j.description,
      "requirements",
      j.requirements,
      "location",
      j.location,
      "employmentType",
      j.employmentType,
      "deadline",
      j.deadline,
      "publishedAt",
      j.publishedAt,
      "status",
      j.status,
      "version",
      j.version,
      "salaryMin",
      j.salaryMin,
      "salaryMax",
      j.salaryMax,
      "available",
      j.isAvailable(clock.instant())
    );
  }

  public Object detail(Long id) {
    var j = get(id);
    if (!j.isAvailable(clock.instant())) {
      try {
        identity.company(j.companyId);
      } catch (Failure e) {
        throw new Failure(404, "NOT_FOUND", "Job is unavailable");
      }
    }
    return dto(j);
  }

  public List<Map<String, Object>> search(
    String keyword,
    String location,
    String type,
    String sort
  ) {
    JobSortOption option;
    try {
      option = JobSortOption.valueOf(sort);
    } catch (Exception e) {
      throw new Failure(400, "INVALID_INPUT", "Unknown sort option");
    }
    var list = jobs
      .findAll()
      .stream()
      .filter(j -> j.isAvailable(clock.instant()))
      .filter(
        j ->
          keyword == null ||
          keyword.isBlank() ||
          (j.title + " " + j.description + " " + j.requirements)
            .toLowerCase(Locale.ROOT)
            .contains(keyword.toLowerCase(Locale.ROOT))
      )
      .filter(
        j ->
          location == null ||
          location.isBlank() ||
          j.location
            .toLowerCase(Locale.ROOT)
            .contains(location.toLowerCase(Locale.ROOT))
      )
      .filter(
        j -> type == null || type.isBlank() || type.equals(j.employmentType)
      )
      .toList();
    return strategies.get(option).sort(list).stream().map(this::dto).toList();
  }

  public Object own(String status) {
    return jobs
      .findByCompanyId(identity.attached().companyId)
      .stream()
      .filter(j -> status == null || status.equals(j.status))
      .map(this::dto)
      .toList();
  }

  private BigDecimal amount(Map<String, Object> in, String key) {
    if (in.get(key) == null || in.get(key).toString().isBlank()) return null;
    try {
      var v = new BigDecimal(in.get(key).toString());
      require(
        v.signum() >= 0 && v.precision() - v.scale() <= 10 && v.scale() <= 2,
        400,
        "INVALID_INPUT",
        "Invalid salary amount"
      );
      return v;
    } catch (NumberFormatException e) {
      throw new Failure(400, "INVALID_INPUT", "Invalid salary amount");
    }
  }

  private void fields(JobPosting j, Map<String, Object> in) {
    j.title = text(in, "title", 150, true);
    j.description = text(in, "description", 10000, false);
    j.requirements = text(in, "requirements", 10000, false);
    j.location = text(in, "location", 150, false);
    j.employmentType = text(in, "employmentType", 30, false);
    require(
      j.employmentType == null ||
        Set.of("FULL_TIME", "PART_TIME", "CONTRACT", "INTERNSHIP").contains(
          j.employmentType
        ),
      400,
      "INVALID_INPUT",
      "Invalid employment type"
    );
    j.deadline = instant(in, "deadline");
    j.salaryMin = amount(in, "salaryMin");
    j.salaryMax = amount(in, "salaryMax");
    require(
      (j.salaryMin == null && j.salaryMax == null) ||
        (j.salaryMin != null &&
          j.salaryMax != null &&
          j.salaryMin.compareTo(j.salaryMax) <= 0),
      400,
      "INVALID_INPUT",
      "Provide a valid minimum and maximum salary, or neither"
    );
  }

  @Transactional
  public Object createDraft(Map<String, Object> in) {
    var r = identity.attached();
    var values = new JobPosting();
    fields(values, in);
    var j = new JobPostingBuilder(r.companyId, r.id)
      .title(values.title)
      .description(values.description)
      .requirements(values.requirements)
      .location(values.location)
      .employmentType(values.employmentType)
      .deadline(values.deadline)
      .salaryRange(values.salaryMin, values.salaryMax)
      .build();
    return dto(jobs.saveAndFlush(j));
  }

  @Transactional
  public Object update(Long id, Map<String, Object> in) {
    var j = found(jobs.lockById(id));
    identity.company(j.companyId);
    version(j.version, in);
    require(
      !"CLOSED".equals(j.status),
      409,
      "INVALID_STAGE",
      "Closed jobs are read-only"
    );
    fields(j, in);
    if ("PUBLISHED".equals(j.status)) j.validatePublication(clock.instant());
    return dto(jobs.saveAndFlush(j));
  }

  @Transactional
  public Object publish(Long id, Map<String, Object> in) {
    var j = found(jobs.lockById(id));
    identity.company(j.companyId);
    version(j.version, in);
    j.publish(clock.instant());
    return dto(jobs.saveAndFlush(j));
  }

  @Transactional
  public void close(Long id, Map<String, Object> in) {
    var j = found(jobs.lockById(id));
    identity.company(j.companyId);
    version(j.version, in);
    j.close();
    jobs.saveAndFlush(j);
  }
}
