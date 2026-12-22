package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamMember;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistrationRound;

@Profile("!demo")
@RestController
@RequestMapping("/api")
public class CourseController {
  private final Db db;
  private final Identity actor;
  private final ICourseAccessReader access;
  private final JdbcTemplate sql;

  public CourseController(Db db, Identity actor, ICourseAccessReader access, JdbcTemplate sql) {
    this.db = db;
    this.actor = actor;
    this.access = access;
    this.sql = sql;
  }

  @GetMapping("/courses")
  public Object courses() {
    var user = actor.user();
    return db.list(
        Course.class,
        "managerId=?1 or instructorId=?1 or id in(select e.courseId from RowEnrollment e,"
            + " RowStudent s where e.studentId=s.id and s.userId=?1)",
        user);
  }

  @GetMapping("/courses/{course}/rounds")
  public Object rounds(@PathVariable String course) {
    var user = actor.user();
    allow(
        access.isCourseManager(course, user)
            || access.isInstructor(course, user)
            || db.one(Enrollment.class, "courseId=?1 and studentId=?2", course, actor.student())
                != null);
    return Map.of(
        "formation",
        db.list(TeamFormationRound.class, "courseId=?1", course),
        "topics",
        db.list(TopicRegistrationRound.class, "courseId=?1", course));
  }

  @GetMapping("/rounds/{round}/applications")
  public Object applications(@PathVariable String round) {
    var user = actor.user();
    var course = db.get(TeamFormationRound.class, round).courseId;
    allow(access.isInstructor(course, user) || access.isCourseManager(course, user));
    return sql.queryForList(
        """
        select a.id application_id,a.sender_id,c.topic_id,c.status choice_status,t.id team_id,t.status team_status,p.id project_id
        from tm_team_application a left join tm_topic_registration c on c.application_id=a.id
        left join tm_project_team t on t.application_id=a.id left join tm_project p on p.team_id=t.id
        where a.round_id=? order by a.id
        """,
        round);
  }

  @GetMapping("/rounds/{round}/plans")
  public Object plans(@PathVariable String round) {
    allow(access.isCourseManager(db.get(TeamFormationRound.class, round).courseId, actor.user()));
    return db.list(TeamPlan.class, "roundId=?1", round);
  }

  @GetMapping("/projects/{id}")
  public Object project(@PathVariable String id) {
    var user = actor.user();
    allow(accessForProject(id, user));
    return db.get(Project.class, id);
  }

  private boolean accessForProject(String id, String user) {
    var p = db.get(Project.class, id);
    var course = db.get(TopicRegistrationRound.class, p.roundId).courseId;
    return access.isCourseManager(course, user)
        || access.isInstructor(course, user)
        || db.one(TeamMember.class, "teamId=?1 and studentId=?2", p.teamId, actor.student())
            != null;
  }
}
