package ro.fils.recruitment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.time.Clock;
import org.apache.pdfbox.pdmodel.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import ro.fils.recruitment.candidates.CandidateService;
import ro.fils.recruitment.model.UserAccount;
import ro.fils.recruitment.repository.*;

class CvStorageTest {
  @TempDir Path temp;

  @Test void storageFailureCannotReplaceCommittedCvMetadata() throws Exception {
    var users = mock(UserAccountRepository.class);
    var cvs = mock(CvDocumentRepository.class);
    var applications = mock(JobApplicationRepository.class);
    var jobs = mock(JobPostingRepository.class);
    var blocked = Files.writeString(temp.resolve("storage-is-a-file"), "blocked");
    var service = new CandidateService(users, cvs, applications, jobs, Clock.systemUTC(), blocked.toString());
    var candidate = new UserAccount(); candidate.id = 1L; candidate.role = "CANDIDATE"; candidate.cvId = 42L;
    byte[] bytes;
    try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
      pdf.addPage(new PDPage()); pdf.save(output); bytes = output.toByteArray();
    }
    var file = new MockMultipartFile("file", "emma.pdf", "application/pdf", bytes);
    assertThrows(IOException.class, () -> service.upload(candidate, file));
    assertEquals(42L, candidate.cvId);
    verifyNoInteractions(users, cvs, applications, jobs);
  }
}
