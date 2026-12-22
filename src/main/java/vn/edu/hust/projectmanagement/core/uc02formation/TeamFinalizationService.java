package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.ICourseAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc03topic.IProjectAssignment;

@Profile("!demo")
@Service
@Transactional
public class TeamFinalizationService {
  private final Db db;
  private final ITeamRepository plans;
  private final IRegistrationRepository entries;
  private final IProjectAssignment projects;
  private final INotificationChannel notifications;
  private final ICourseAccessReader access;
  private final Identity actor;

  public TeamFinalizationService(
      Db db,
      ITeamRepository plans,
      IRegistrationRepository entries,
      IProjectAssignment projects,
      INotificationChannel notifications,
      ICourseAccessReader access,
      Identity actor) {
    this.db = db;
    this.plans = plans;
    this.entries = entries;
    this.projects = projects;
    this.notifications = notifications;
    this.access = access;
    this.actor = actor;
  }

  public void recordLeader(String teamId, String student) {
    var team = db.lock(ProjectTeam.class, teamId);
    var members = db.list(TeamMember.class, "teamId=?1", teamId);
    var caller = actor.student();
    allow(members.stream().anyMatch(m -> caller.equals(m.studentId)));
    check(members.stream().noneMatch(team::hasLeader), "Nhóm đã có trưởng nhóm");
    team.assignLeader(
        found(members.stream().filter(m -> student.equals(m.studentId)).findFirst().orElse(null)));
  }

  public List<ProjectTeam> finalizeTeams(String id, int version, Map<String, String> leaders) {
    var r = db.lock(TeamFormationRound.class, plans.findPlan(id).roundId);
    allow(access.isCourseManager(r.courseId, actor.user()));
    // All commands changing registrations and plans lock the formation round first.
    var p = db.lock(TeamPlan.class, id);
    var rows = plans.allocations(id);
    var regs = entries.findByRound(r.id).stream().collect(Collectors.toMap(x -> x.id, x -> x));
    p.validate(regs.size(), rows.size(), version);
    Map<String, String> placement = new HashMap<>();
    for (var a : rows) {
      var x = found(regs.get(a.registrationId));
      if (x.applicationId != null) {
        check(
            !placement.containsKey(x.applicationId)
                || Objects.equals(placement.get(x.applicationId), a.proposedTeam),
            "Không được tách đơn");
        placement.put(x.applicationId, a.proposedTeam);
      }
    }
    var groups =
        rows.stream()
            .filter(a -> !a.awaitingMatching())
            .collect(Collectors.groupingBy(a -> a.proposedTeam, TreeMap::new, Collectors.toList()));
    check(!groups.isEmpty(), "Chưa có nhóm");
    var teams = new ArrayList<ProjectTeam>();
    var members = new ArrayList<TeamMember>();
    for (var group : groups.entrySet()) {
      var items = group.getValue();
      check(items.size() == r.size(), "Cần điều chỉnh quy mô hoặc đưa nhóm vào danh sách chờ");
      var apps =
          items.stream()
              .map(a -> regs.get(a.registrationId).applicationId)
              .filter(Objects::nonNull)
              .distinct()
              .toList();
      check(apps.size() <= 1, "Không gộp hai đơn");
      var app =
          apps.isEmpty()
              ? entries.saveApplication(TeamApplication.fromMatches(r.id))
              : db.lock(TeamApplication.class, apps.getFirst());
      var team = new ProjectTeam();
      team.planId = id;
      team.roundId = r.id;
      team.name = need(group.getKey());
      team.applicationId = app.id;
      team.status = app.senderId == null ? "PENDING_TOPIC_CONFIRMATION" : "CONFIRMED";
      for (var allocation : items) {
        var reg = regs.get(allocation.registrationId);
        app.addMember(reg);
        var m = new TeamMember();
        m.teamId = team.id;
        m.studentId = reg.studentId;
        m.specialty = allocation.proposedRole;
        m.changeRole("MEMBER");
        if (m.studentId.equals(leaders.get(team.name))) team.assignLeader(m);
        members.add(m);
      }
      if (!leaders.isEmpty())
        check(members.stream().anyMatch(team::hasLeader), "Cần chọn trưởng nhóm trong nhóm");
      teams.add(team);
    }
    plans.save(p, teams);
    members.forEach(db::add);
    db.flush();
    teams.forEach(t -> projects.tryCreateProject(t.applicationId));
    notifications.notifyResults(p, rows);
    return teams;
  }
}
