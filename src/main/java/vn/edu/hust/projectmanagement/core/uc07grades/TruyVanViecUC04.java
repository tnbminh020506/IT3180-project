package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc04work.IProjectTaskReader;
import vn.edu.hust.projectmanagement.core.uc04work.Task;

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
