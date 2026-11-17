package ro.fils.recruitment.candidates;

import static ro.fils.recruitment.shared.Rules.*;

import java.nio.file.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CvStorageService {

  private final Path root;

  public CvStorageService(@Value("${app.cv-storage}") String path) {
    root = Path.of(path).toAbsolutePath().normalize();
  }

  public String storeValidatedPdf(MultipartFile file) {
    require(!file.isEmpty(), 400, "INVALID_PDF", "Choose a nonempty PDF");
    require(
      file.getSize() <= 5 * 1024 * 1024,
      413,
      "FILE_TOO_LARGE",
      "PDF must not exceed 5 MiB"
    );
    require(
      file.getOriginalFilename() != null &&
        file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".pdf") &&
        "application/pdf".equals(file.getContentType()),
      415,
      "UNSUPPORTED_FILE",
      "Only PDF documents are accepted"
    );
    try {
      byte[] data = file.getBytes();
      try (var pdf = Loader.loadPDF(data)) {
        require(
          !pdf.isEncrypted() && pdf.getNumberOfPages() > 0,
          400,
          "INVALID_PDF",
          "Choose a readable unencrypted PDF"
        );
      }
      String key = UUID.randomUUID() + ".pdf";
      Files.createDirectories(root);
      Files.write(root.resolve(key), data, StandardOpenOption.CREATE_NEW);
      return key;
    } catch (Failure e) {
      throw e;
    } catch (org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException e) {
      throw new Failure(400, "INVALID_PDF", "Encrypted PDFs are not accepted");
    } catch (java.io.IOException e) {
      throw new Failure(400, "INVALID_PDF", "PDF cannot be read or stored");
    }
  }

  public Path load(String key) {
    Path p = root.resolve(key).normalize();
    require(
      p.getParent().equals(root) && Files.isRegularFile(p),
      404,
      "FILE_NOT_FOUND",
      "CV document is unavailable"
    );
    return p;
  }

  public void removeNew(String key) {
    try {
      Files.deleteIfExists(root.resolve(key));
    } catch (java.io.IOException e) {
      org.slf4j.LoggerFactory.getLogger(getClass()).warn(
        "New CV cleanup failed"
      );
    }
  }
}
