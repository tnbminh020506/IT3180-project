package vn.edu.hust.projectmanagement.core.uc04work;

import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Course;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistrationRound;

@Profile("!demo")
@Component
public class MilestoneQuery implements IMilestoneReader {
  private final Db db;

  public MilestoneQuery(Db db) {
    this.db = db;
  }

  public Instant get(Project p) {
    var c = db.get(Course.class, db.get(TopicRegistrationRound.class, p.roundId).courseId);
    var date = c.criteriaNode().path("endDate");
    if (!date.isString()) return p.endDate;
    Instant end = Instant.parse(date.asString());
    return p.endDate == null || end.isBefore(p.endDate) ? end : p.endDate;
  }
}
