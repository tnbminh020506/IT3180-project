package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamFormationRound;

@Profile("!demo")
@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class WorkspaceController {
  private final Identity actor;
  private final JdbcTemplate sql;
  private final Db db;
  private final IProjectAccessReader projects;

  WorkspaceController(Identity actor, JdbcTemplate sql, Db db, IProjectAccessReader projects) {
    this.actor = actor;
    this.sql = sql;
    this.db = db;
    this.projects = projects;
  }

  @GetMapping("/me")
  public Object me() {
    return sql.queryForMap(
        """
        select u.id,u.full_name,s.id student_id,exists(select 1 from tm_student_profile
          where student_id=s.id) as has_profile
        from tm_user u left join tm_student s on s.user_id=u.id where u.id=?
        """,
        actor.user());
  }

  @GetMapping("/rounds/{id}/directory")
  public Object directory(@PathVariable String id) {
    var course = db.get(Course.class, db.get(TeamFormationRound.class, id).courseId);
    var user = actor.user();
    var teacher = course.instructorId.equals(user);
    var staff = teacher || course.managerId.equals(user);
    String student = staff ? null : actor.student();
    allow(staff || db.one(Enrollment.class, "courseId=?1 and studentId=?2", course.id, student) != null);
    return Map.of(
        "finalized",
        sql.queryForObject(
            "select exists(select 1 from tm_team_plan where round_id=? and status='FINAL')",
            Boolean.class,
            id),
        "entries",
        sql.queryForList(
            """
            select r.student_id,u.full_name,r.application_id,r.preferred_role,r.preferred_topic_id,
              m.id member_id,m.team_role,
              case when ? or r.student_id=? then r.preference end preference
            from tm_participation_registration r join tm_student s on s.id=r.student_id
              join tm_user u on u.id=s.user_id left join tm_project_team t on t.application_id=r.application_id
              left join tm_team_member m on m.team_id=t.id and m.student_id=s.id
            where r.round_id=? and (? or s.id=? or r.application_id is not null)
            order by u.full_name
            """,
            staff,
            student,
            id,
            staff,
            student),
        "applications",
        sql.queryForList(
            """
            select a.id,a.sender_id,c.topic_id,c.status,t.name,t.id team_id,p.id project_id,
              p.status project_status,pr.id proposal_id,pr.content,
              (select content from tm_proposal_feedback where proposal_id=pr.id order by at desc limit 1) feedback
            from tm_team_application a
              left join tm_topic_registration c on c.application_id=a.id
              left join tm_project_team t on t.application_id=a.id left join tm_project p on p.team_id=t.id
              left join tm_topic_proposal pr on pr.registration_id=c.id and (? or exists (
                  select 1 from tm_participation_registration where application_id=a.id and student_id=?))
            where a.round_id=? order by t.name,a.id
            """,
            teacher,
            student,
            id));
  }

  @GetMapping("/projects/{id}/board")
  public Object board(@PathVariable String id) {
    var user = actor.user();
    boolean teacher = projects.isInstructor(id, user);
    allow(teacher || projects.isMember(id, user));
    return Map.of(
        "tasks",
        sql.queryForList(
            """
            select t.*,a.member_id,a.accepted_at,u.id update_id,u.percentage,u.note,u.result
            from tm_task t join tm_task_plan p on p.id=t.plan_id
            left join tm_task_assignment a on a.task_id=t.id and a.finished_at is null
            left join lateral (select * from tm_progress_update where task_id=t.id order by at desc limit 1) u on true
            where p.project_id=? order by t.week,t.deadline,t.title
            """,
            id),
        "comments",
        sql.queryForList(
            """
            select u.full_name,c.text,c.at from tm_progress_comment c join tm_user u on u.id=c.author_id
            where c.project_id=? order by c.at desc
            """,
            id),
        "reports",
        sql.queryForList(
            """
            select id,published_at,appeal_until from tm_final_report
            where project_id=? and (? or published_at is not null)
            """,
            id,
            teacher));
  }
}
