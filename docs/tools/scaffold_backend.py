"""Initial source scaffolding. Generated Java files are the maintained implementation."""
from pathlib import Path
import textwrap

ROOT=Path(__file__).resolve().parents[2]/'web_app'
B=ROOT/'backend'
SRC=B/'src/main/java/ro/fils/recruitment'
def write(p,s):
 p.parent.mkdir(parents=True,exist_ok=True); p.write_text(textwrap.dedent(s).strip()+'\n',encoding='utf-8')
def java(pkg,name,body):
 write(SRC/pkg/(name+'.java'),'package ro.fils.recruitment.'+pkg+';\n'+body)

write(ROOT/'.gitignore','''
.local.env
storage/
backend/target/
frontend/node_modules/
frontend/dist/
frontend/.angular/
*.log
''')
write(B/'pom.xml','''
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
 <modelVersion>4.0.0</modelVersion><parent><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-parent</artifactId><version>3.5.16</version><relativePath/></parent>
 <groupId>ro.fils</groupId><artifactId>recruitment</artifactId><version>0.1.0</version><name>Recruitment Platform</name>
 <properties><java.version>21</java.version></properties>
 <dependencies>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
  <dependency><groupId>com.mysql</groupId><artifactId>mysql-connector-j</artifactId><scope>runtime</scope></dependency>
  <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-core</artifactId></dependency>
  <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-mysql</artifactId></dependency>
  <dependency><groupId>org.apache.pdfbox</groupId><artifactId>pdfbox</artifactId><version>3.0.6</version></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
  <dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-test</artifactId><scope>test</scope></dependency>
 </dependencies>
 <build><plugins><plugin><groupId>org.springframework.boot</groupId><artifactId>spring-boot-maven-plugin</artifactId></plugin></plugins></build>
 <profiles><profile><id>mysql-it</id><build><plugins><plugin><groupId>org.apache.maven.plugins</groupId><artifactId>maven-failsafe-plugin</artifactId><executions><execution><goals><goal>integration-test</goal><goal>verify</goal></goals></execution></executions></plugin></plugins></build></profile></profiles>
</project>
''')
write(B/'src/main/resources/application.yml','''
server:
  address: 127.0.0.1
  port: ${APP_PORT:8080}
  servlet:
    session:
      cookie:
        http-only: true
        same-site: lax
spring:
  datasource:
    url: ${DB_URL:jdbc:mysql://127.0.0.1:3306/recruitment_platform?connectionTimeZone=UTC}
    username: ${DB_USERNAME:recruitment_app}
    password: ${DB_PASSWORD:}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        jdbc:
          time_zone: UTC
  servlet:
    multipart:
      max-file-size: 6MB
      max-request-size: 7MB
app:
  cv-storage: ${CV_STORAGE_DIR:../storage/cvs}
''')
write(SRC/'RecruitmentApplication.java','''
package ro.fils.recruitment;
import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication @EnableScheduling
public class RecruitmentApplication {
 public static void main(String[] args){SpringApplication.run(RecruitmentApplication.class,args);}
 @Bean Clock clock(){return Clock.systemUTC();}
}
''')
java('shared','BaseEntity','''
import jakarta.persistence.*;
@MappedSuperclass public abstract class BaseEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
}
''')
entities={
'identity/User':('users', '''public String email; public String passwordHash; public String name; public String role;'''),
'company/Company':('companies','''public String name; @Column(columnDefinition="TEXT") public String description; public String location; public String website; public String joinCodeHash;'''),
'company/RecruiterProfile':('recruiter_profiles','''public Long userId; public Long companyId;'''),
'candidates/CandidateProfile':('candidate_profiles','''public Long userId; @Column(columnDefinition="TEXT") public String summary; @Column(columnDefinition="TEXT") public String skills; @Column(columnDefinition="TEXT") public String education; @Column(columnDefinition="TEXT") public String experience; public Long currentCvId;
 public boolean isComplete(){return summary!=null&&!summary.isBlank()&&currentCvId!=null;}'''),
'candidates/CvDocument':('cv_documents','''public Long candidateId; public String storageKey; public String originalName; public long sizeBytes; public java.time.Instant uploadedAt;'''),
'jobs/JobPosting':('job_postings','''public Long companyId; public Long authorRecruiterId; public String title; @Column(columnDefinition="TEXT") public String description; @Column(columnDefinition="TEXT") public String requirements; public String location; public String employmentType; @Column(precision=12,scale=2) public java.math.BigDecimal salaryMin; @Column(precision=12,scale=2) public java.math.BigDecimal salaryMax; public String status="DRAFT"; public java.time.Instant publishedAt; public java.time.Instant deadline; @Version public long version;
 public boolean isAvailable(java.time.Instant now){return "PUBLISHED".equals(status)&&deadline!=null&&now.isBefore(deadline);}
 public void publish(java.time.Instant now){ro.fils.recruitment.shared.Rules.require("DRAFT".equals(status),409,"INVALID_STAGE","Only drafts can be published"); validatePublication(now);status="PUBLISHED";publishedAt=now;}
 public void validatePublication(java.time.Instant now){ro.fils.recruitment.shared.Rules.require(title!=null&&!title.isBlank()&&description!=null&&!description.isBlank()&&requirements!=null&&!requirements.isBlank()&&location!=null&&!location.isBlank()&&employmentType!=null&&deadline!=null&&deadline.isAfter(now),400,"INCOMPLETE_JOB","Complete all publication fields and choose a future deadline");}
 public void close(){ro.fils.recruitment.shared.Rules.require("PUBLISHED".equals(status),409,"INVALID_STAGE","Only published jobs can be closed");status="CLOSED";}'''),
'applications/JobApplication':('applications','''public Long candidateId; public Long jobId; public Long submittedCvId; @Column(columnDefinition="TEXT") public String submittedProfileSnapshot; @Column(columnDefinition="TEXT") public String coverLetter; public String status="SUBMITTED"; public java.time.Instant submittedAt; @Version public long version;
 public void transitionTo(String target){ro.fils.recruitment.shared.Rules.require(allowed(status,target),409,"INVALID_TRANSITION","This application transition is not allowed");status=target;}
 public static boolean terminal(String s){return java.util.Set.of("HIRED","REJECTED","WITHDRAWN").contains(s);}
 public static boolean allowed(String from,String to){if(terminal(from))return false; if(java.util.Set.of("REJECTED","WITHDRAWN").contains(to))return true; return to.equals(java.util.Map.of("SUBMITTED","SCREENING","SCREENING","INTERVIEW","INTERVIEW","OFFERED","OFFERED","HIRED").get(from));}'''),
'applications/ApplicationStatusHistory':('application_status_history','''public Long applicationId; public String oldStatus; public String newStatus; public Long actorUserId; public java.time.Instant changedAt; public String reason;'''),
'interviews/Interview':('interviews','''public Long applicationId; public Long interviewerRecruiterId; public java.time.Instant startAt; public java.time.Instant endAt; public String displayZone; public String mode; public String meetingDetails; public String status="SCHEDULED"; @Column(columnDefinition="TEXT") public String privateFeedback; public long scheduleVersion=1; @Version public long version;
 public void cancel(){status="CANCELLED";}
 public void complete(String feedback){status="COMPLETED";privateFeedback=feedback;}
 public void reschedule(java.time.Instant start,java.time.Instant end,String zone){startAt=start;endAt=end;displayZone=zone;scheduleVersion++;}'''),
'notifications/Notification':('notifications','''public Long recipientUserId; public String type; public String message; public String targetType; public Long targetId; public java.time.Instant createdAt; public java.time.Instant readAt; public String reminderKey;
 public void markRead(java.time.Instant now){if(readAt==null)readAt=now;}''')}
repos={
'User':'java.util.Optional<User> findByEmail(String email);',
'CandidateProfile':'java.util.Optional<CandidateProfile> findByUserId(Long id);',
'RecruiterProfile':'java.util.Optional<RecruiterProfile> findByUserId(Long id); java.util.List<RecruiterProfile> findByCompanyId(Long id);',
'Company':'java.util.Optional<Company> findByJoinCodeHash(String hash);',
'CvDocument':'',
'JobPosting':'''java.util.List<JobPosting> findByCompanyId(Long id);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @org.springframework.data.jpa.repository.Query("select j from JobPosting j where j.id=:id") java.util.Optional<JobPosting> lockById(@org.springframework.data.repository.query.Param("id") Long id);''',
'JobApplication':'''boolean existsByCandidateIdAndJobId(Long candidate,Long job); java.util.List<JobApplication> findByCandidateId(Long id); java.util.List<JobApplication> findByJobId(Long id);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @org.springframework.data.jpa.repository.Query("select a from JobApplication a where a.id=:id") java.util.Optional<JobApplication> lockById(@org.springframework.data.repository.query.Param("id") Long id);''',
'ApplicationStatusHistory':'java.util.List<ApplicationStatusHistory> findByApplicationIdOrderByChangedAtAscIdAsc(Long id);',
'Interview':'''java.util.List<Interview> findByApplicationIdOrderByStartAtAsc(Long id);
 java.util.List<Interview> findByStatusAndStartAtGreaterThanAndStartAtLessThanEqual(String status,java.time.Instant now,java.time.Instant end);''',
'Notification':'java.util.List<Notification> findByRecipientUserIdOrderByCreatedAtDescIdDesc(Long id); long countByRecipientUserIdAndReadAtIsNull(Long id); boolean existsByReminderKey(String key);'}
for key,(table,fields) in entities.items():
 pkg,name=key.split('/')
 java(pkg,name,'import jakarta.persistence.*;\nimport ro.fils.recruitment.shared.BaseEntity;\n@Entity @Table(name="'+table+'") public class '+name+' extends BaseEntity {\n'+fields+'\n}')
 java(pkg,name+'Repository','import org.springframework.data.jpa.repository.JpaRepository;\npublic interface '+name+'Repository extends JpaRepository<'+name+',Long> {\n'+repos[name]+'\n}')
print('Backend skeleton and domain/repository sources created')
