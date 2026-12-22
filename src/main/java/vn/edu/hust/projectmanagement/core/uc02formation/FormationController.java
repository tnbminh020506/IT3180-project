package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc03topic.ITopicRegistration;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRequest;

@Profile("!demo")
@RestController
@RequestMapping("/api")
public class FormationController {
  private final TeamRegistrationService registrations;
  private final TeamPlanningService planning;
  private final TeamFinalizationService finish;
  private final ITopicRegistration topics;
  private final Identity actor;
  private final JdbcTemplate sql;

  public FormationController(
      TeamRegistrationService registrations,
      TeamPlanningService planning,
      TeamFinalizationService finish,
      ITopicRegistration topics,
      Identity actor,
      JdbcTemplate sql) {
    this.registrations = registrations;
    this.planning = planning;
    this.finish = finish;
    this.topics = topics;
    this.actor = actor;
    this.sql = sql;
  }

  record Open(Instant from, Instant until, int size) {}

  record Group(Map<String, String> roles, TopicRequest choice) {}

  @PostMapping("/courses/{course}/rounds")
  public Object open(@PathVariable String course, @RequestBody Open o) {
    return planning.open(course, o.from, o.until, o.size);
  }

  @PostMapping("/rounds/{r}/registration")
  public Object register(@PathVariable String r, @RequestBody TeamRegistrationService.Entry e) {
    return registrations.register(r, e);
  }

  @PutMapping("/rounds/{r}/registration")
  public Object change(@PathVariable String r, @RequestBody TeamRegistrationService.Entry e) {
    return registrations.change(r, e);
  }

  @PostMapping("/rounds/{r}/applications")
  public Object apply(@PathVariable String r, @RequestBody Group g) {
    return registrations.createApplication(r, g.roles, need(g.choice));
  }

  @PutMapping("/rounds/{r}/application/{app}")
  public void move(@PathVariable String r, @PathVariable String app) {
    registrations.changeGroup(r, app);
  }

  @PostMapping("/applications/{app}/choice")
  public Object choose(@PathVariable String app, @RequestBody TopicRequest c) {
    return topics.registerTopic(app, c);
  }

  @PostMapping("/rounds/{r}/plans")
  public Object draft(@PathVariable String r) {
    return planning.createDraft(r);
  }

  @GetMapping("/rounds/{r}/suggestions")
  public Object suggest(@PathVariable String r) {
    return planning.suggest(r);
  }

  @GetMapping("/rounds/{r}/feasible")
  public boolean feasible(@PathVariable String r) {
    return planning.checkFeasibility(r);
  }

  @PutMapping("/rounds/{r}/criteria")
  public void size(@PathVariable String r, @RequestParam int size) {
    planning.updateCriteria(r, size);
  }

  @GetMapping("/plans/{id}")
  public Object view(@PathVariable String id) {
    return planning.viewPlan(id);
  }

  @PatchMapping("/plans/{id}")
  public void adjust(
      @PathVariable String id, @RequestParam int version, @RequestBody Map<String, String> teams) {
    planning.adjust(id, version, teams);
  }

  @PostMapping("/plans/{id}/finalize")
  public Object finalizeTeams(
      @PathVariable String id,
      @RequestParam int version,
      @RequestBody Map<String, String> leaders) {
    return finish.finalizeTeams(id, version, leaders);
  }

  @PostMapping("/applications/{app}/representative")
  public void represent(@PathVariable String app) {
    registrations.represent(app);
  }

  @PostMapping("/teams/{id}/leader")
  public void leader(@PathVariable String id, @RequestParam String student) {
    finish.recordLeader(id, student);
  }

  @GetMapping("/registrations")
  public Object mine() {
    return sql.queryForList(
        """
        select r.*,t.id team_id,t.status,m.id member_id,m.team_role,p.id project_id,n.message,c.topic_id,c.representative_id,c.status choice_status
        from tm_participation_registration r left join tm_project_team t on t.application_id=r.application_id
        left join tm_team_member m on m.team_id=t.id and m.student_id=r.student_id
        left join tm_project p on p.team_id=t.id left join tm_team_plan plan on plan.round_id=r.round_id and plan.status='FINAL'
        left join tm_notification n on n.plan_id=plan.id and n.student_id=r.student_id
        left join tm_topic_registration c on c.application_id=r.application_id where r.student_id=?
        """,
        actor.student());
  }
}
