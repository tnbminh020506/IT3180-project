package vn.edu.hust.projectmanagement.core;

import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class TruyVanViecUC04 implements DocNhiemVuDuAn {
  private final IProjectTaskReader source;

  public TruyVanViecUC04(IProjectTaskReader source) {
    this.source = source;
  }

  public List<Task> doc(String p, Instant at) {
    return source.read(p, at);
  }
}
