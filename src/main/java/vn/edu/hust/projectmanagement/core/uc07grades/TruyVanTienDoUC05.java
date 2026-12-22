package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc05progress.IProjectProgressReader;
import vn.edu.hust.projectmanagement.core.uc05progress.ProgressSummary;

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
