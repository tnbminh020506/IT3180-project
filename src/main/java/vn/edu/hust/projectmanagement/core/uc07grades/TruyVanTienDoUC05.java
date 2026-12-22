package vn.edu.hust.projectmanagement.core;

import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class TruyVanTienDoUC05 implements DocTienDoDuAn {
  private final IProjectProgressReader source;

  public TruyVanTienDoUC05(IProjectProgressReader source) {
    this.source = source;
  }

  public ProgressSummary doc(String p, Instant at) {
    return source.read(p, at);
  }
}
