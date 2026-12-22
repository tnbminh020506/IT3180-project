package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.IProjectAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc02formation.ITeamMemberReader;

@Profile("!demo")
@Service
@Transactional
public class TaskAssignmentService {
  private final Db db;
  private final ITaskRepository tasks;
  private final Identity actor;
  private final IProjectAccessReader access;
  private final ITeamMemberReader members;

  public TaskAssignmentService(
      Db db,
      ITaskRepository tasks,
      Identity actor,
      IProjectAccessReader access,
      ITeamMemberReader members) {
    this.db = db;
    this.tasks = tasks;
    this.actor = actor;
    this.access = access;
    this.members = members;
  }

  public Task assign(String id, int v, String member) {
    var t = tasks.writable(id, v);
    var p = tasks.project(t);
    allow(access.isTeamLeader(p.id, actor.user()) && members.isMember(p.teamId, member));
    check(tasks.current(id) == null, "Đã phân công");
    db.add(t.assignment(member));
    return tasks.save(t, v);
  }

  public Task receive(String id, int v) {
    var t = tasks.writable(id, v);
    t.accept(found(tasks.current(id)), access.member(tasks.project(t).id, actor.user()).id);
    return tasks.save(t, v);
  }

  public Task claimTask(String id, int v) {
    var t = tasks.writable(id, v);
    var member = access.member(tasks.project(t).id, actor.user());
    check(tasks.current(id) == null, "Đã có người nhận");
    t.accept(db.add(t.assignment(member.id)), member.id);
    return tasks.save(t, v);
  }

  public List<Task> listAvailableTasks(String p) {
    allow(access.isMember(p, actor.user()));
    return tasks.findAvailableTasks(p);
  }

  public List<Task> myTasks(String p) {
    return tasks.findByMember(p, access.member(p, actor.user()).id);
  }
}
