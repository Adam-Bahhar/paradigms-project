package ro.fils.recruitment.company;

import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fils.recruitment.model.*;
import ro.fils.recruitment.repository.*;
import ro.fils.recruitment.shared.*;

@Service
public class CompanyService {

  public record Values(
    @NotBlank @Size(max = 160) String name,
    @Size(max = 16000) String description,
    @Size(max = 160) String location,
    @Size(max = 500) String website,
    long version
  ) {}

  private final CompanyRepository companies;
  private final UserAccountRepository users;

  public CompanyService(CompanyRepository c, UserAccountRepository u) {
    companies = c;
    users = u;
  }

  public static String hash(String raw) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          raw.getBytes(StandardCharsets.UTF_8)
        )
      );
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public Map<String, Object> view(Company c) {
    var m = new LinkedHashMap<String, Object>();
    m.put("id", c.id);
    m.put("version", c.version);
    m.put("name", c.name);
    m.put("description", c.description);
    m.put("location", c.location);
    m.put("website", c.website);
    return m;
  }

  public Company get(Long id) {
    return companies.findById(id).orElseThrow(ApiException::missing);
  }

  private void fields(Company c, Values v) {
    Rules.url(v.website());
    c.name = v.name().strip();
    c.description = v.description();
    c.location = v.location();
    c.website = v.website();
  }

  @Transactional
  public Map<String, Object> create(UserAccount actor, Values v) {
    Rules.role(actor, "RECRUITER");
    var u = users.lockById(actor.id).orElseThrow(ApiException::missing);
    if (u.companyId != null) throw ApiException.conflict(
      "You already belong to a company."
    );
    byte[] bytes = new byte[24];
    new SecureRandom().nextBytes(bytes);
    String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    var c = new Company();
    fields(c, v);
    c.joinCodeHash = hash(code);
    companies.saveAndFlush(c);
    u.companyId = c.id;
    users.save(u);
    var result = view(c);
    result.put("joinCode", code);
    return result;
  }

  @Transactional
  public Map<String, Object> join(UserAccount actor, String raw) {
    Rules.role(actor, "RECRUITER");
    var u = users.lockById(actor.id).orElseThrow(ApiException::missing);
    if (u.companyId != null) throw ApiException.conflict(
      "You already belong to a company."
    );
    var c = companies
      .findByJoinCodeHash(hash(raw.strip()))
      .orElseThrow(() -> ApiException.bad("This company code is not valid."));
    u.companyId = c.id;
    users.save(u);
    return view(c);
  }

  @Transactional
  public Map<String, Object> update(UserAccount actor, Values v) {
    if (actor.companyId == null) throw ApiException.conflict(
      "Create or join a company first."
    );
    var c = companies
      .lockById(actor.companyId)
      .orElseThrow(ApiException::missing);
    Rules.company(actor, c.id);
    Rules.version(c, v.version());
    fields(c, v);
    companies.saveAndFlush(c);
    return view(c);
  }
}
