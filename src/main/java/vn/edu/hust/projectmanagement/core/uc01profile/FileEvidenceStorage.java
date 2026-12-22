package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class FileEvidenceStorage implements IEvidenceStorage {
  private final Path root =
      Path.of(System.getenv().getOrDefault("TEAMMATCH_FILES", "data/evidence"));

  public String upload(org.springframework.web.multipart.MultipartFile file) {
    check(!file.isEmpty(), "Tệp trống");
    String key = id();
    try {
      Files.createDirectories(root);
      file.transferTo(root.resolve(key).toAbsolutePath());
      return key;
    } catch (IOException e) {
      discard(key);
      throw new UncheckedIOException(e);
    }
  }

  public void discard(String key) {
    try {
      Files.deleteIfExists(root.resolve(key));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
