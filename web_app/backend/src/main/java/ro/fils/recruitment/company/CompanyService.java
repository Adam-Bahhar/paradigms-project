package ro.fils.recruitment.company;

import static ro.fils.recruitment.shared.Rules.*;

import java.security.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.identity.*;

@Service
public class CompanyService {

  private final CompanyRepository companies;
  private final RecruiterProfileRepository recruiters;
  private final IdentityService identity;

  public CompanyService(
    CompanyRepository c,
    RecruiterProfileRepository r,
    IdentityService i
  ) {
    companies = c;
    recruiters = r;
    identity = i;
  }

  public Map<String, Object> dto(Company c) {
    return map(
      "id",
      c.id,
      "name",
      c.name,
      "description",
      c.description,
      "location",
      c.location,
      "website",
      c.website
    );
  }

  public Company get(Long id) {
    return found(companies.findById(id));
  }

  public Map<String, Object> own() {
    return dto(get(identity.attached().companyId));
  }

  public static String hash(String code) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          code.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        )
      );
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private void fields(Company c, Map<String, Object> in) {
    c.name = text(in, "name", 150, true);
    c.description = text(in, "description", 5000, false);
    c.location = text(in, "location", 150, false);
    c.website = text(in, "website", 500, false);
    url(c.website, "website");
  }

  @Transactional
  public Map<String, Object> create(Map<String, Object> in) {
    var r = identity.recruiter();
    require(
      r.companyId == null,
      409,
      "ALREADY_ATTACHED",
      "You already belong to a company"
    );
    byte[] bytes = new byte[16];
    new SecureRandom().nextBytes(bytes);
    String code = HexFormat.of().formatHex(bytes);
    var c = new Company();
    fields(c, in);
    c.joinCodeHash = hash(code);
    companies.saveAndFlush(c);
    r.companyId = c.id;
    recruiters.save(r);
    return map("company", dto(c), "joinCode", code);
  }

  @Transactional
  public Map<String, Object> join(String code) {
    var r = identity.recruiter();
    require(
      r.companyId == null,
      409,
      "ALREADY_ATTACHED",
      "You already belong to a company"
    );
    require(
      code != null && code.trim().matches("(?i)[a-f0-9]{32}"),
      400,
      "INVALID_CODE",
      "Invalid company join code"
    );
    var c = companies
      .findByJoinCodeHash(hash(code.trim().toLowerCase(Locale.ROOT)))
      .orElseThrow(() ->
        new Failure(400, "INVALID_CODE", "Invalid company join code")
      );
    r.companyId = c.id;
    recruiters.save(r);
    return dto(c);
  }

  @Transactional
  public Map<String, Object> update(Map<String, Object> in) {
    var c = get(identity.attached().companyId);
    fields(c, in);
    return dto(companies.save(c));
  }
}
