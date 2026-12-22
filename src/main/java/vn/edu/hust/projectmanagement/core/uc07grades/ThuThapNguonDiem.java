package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Course;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.IProjectMemberReader;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistrationRound;

@Profile("!demo")
@Component
public class ThuThapNguonDiem {
  private final DocNhiemVuDuAn tasks;
  private final DocTienDoDuAn progress;
  private final DocKetQuaDanhGia reviews;
  private final IProjectMemberReader members;
  private final Db db;

  public ThuThapNguonDiem(
      DocNhiemVuDuAn tasks,
      DocTienDoDuAn progress,
      DocKetQuaDanhGia reviews,
      IProjectMemberReader members,
      Db db) {
    this.tasks = tasks;
    this.progress = progress;
    this.reviews = reviews;
    this.members = members;
    this.db = db;
  }

  public AnhChupNguonDiem doc(Project project, Instant at) {
    String p = project.id;
    var course =
        db.get(Course.class, db.get(TopicRegistrationRound.class, project.roundId).courseId);
    var ids = members.get(p).stream().map(m -> m.id).collect(Collectors.toSet());
    return new AnhChupNguonDiem(
        at,
        tasks.doc(p, at),
        progress.doc(p, at),
        reviews.doc(p, at),
        ids,
        course.criteriaNode().path("teamWeight").asDouble(0.5));
  }
}
