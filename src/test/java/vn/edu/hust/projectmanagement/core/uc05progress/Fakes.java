package vn.edu.hust.projectmanagement.core.uc05progress;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.Assignment;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;

/** In-memory stand-ins for UC04, core/shared and the database, following the port contracts. */
final class Fakes {
  private Fakes() {}

  static final class Tasks implements ITaskProgressPort {
    final Map<String, TaskState> rows = new HashMap<>();
    final Map<String, Assignment> current = new HashMap<>();
    final Set<String> inactiveProjects = new HashSet<>();

    TaskState add(String id, String project, Instant deadline, String member) {
      var t = new TaskState(id, project, id, deadline, 0, "NOT_STARTED", "OPEN");
      rows.put(id, t);
      if (member != null) current.put(id, new Assignment(member, deadline.minusSeconds(86400), null));
      return t;
    }

    public TaskState find(String id) {
      return rows.get(id);
    }

    public TaskState writable(String id, int version) {
      var t = Rules.found(rows.get(id));
      Rules.check(!inactiveProjects.contains(t.projectId()), "Dự án đã kết thúc");
      Rules.check(t.version() == version && !TaskProgress.isCompleted(t), "Nhiệm vụ đã thay đổi hoặc đã duyệt");
      return t;
    }

    public Assignment current(String id) {
      return current.get(id);
    }

    public List<TaskState> byProject(String p) {
      return rows.values().stream().filter(t -> t.projectId().equals(p)).toList();
    }

    public List<TaskState> byMember(String p, String m) {
      return byProject(p).stream()
          .filter(t -> current.containsKey(t.id()) && current.get(t.id()).memberId().equals(m))
          .toList();
    }

    public TaskState save(String id, int version, String reported, String approval) {
      var t = rows.get(id);
      Rules.check(t.version() == version, "Nhiệm vụ đã thay đổi");
      var n = new TaskState(t.id(), t.projectId(), t.title(), t.deadline(), version + 1, reported, approval);
      rows.put(id, n);
      return n;
    }
  }

  /** members: user -> member id; one project "p" unless noted. */
  static final class Access implements IProjectAccessReader {
    String user;
    final Map<String, String> members = new HashMap<>();
    final Set<String> leaders = new HashSet<>();
    String instructor = "gv";
    String manager = "ql";
    boolean active = true;

    Access as(String u) {
      user = u;
      return this;
    }

    public String user() {
      return user;
    }

    public String member(String project) {
      return members.get(user);
    }

    public boolean isTeamLeader(String project, String member) {
      return leaders.contains(member);
    }

    public boolean isInstructor(String project) {
      return instructor.equals(user);
    }

    public boolean isManager(String project) {
      return manager.equals(user);
    }

    public boolean isActive(String project) {
      return active;
    }
  }

  static final class Repo implements IProgressRepository {
    final List<ProgressUpdate> updates = new ArrayList<>();
    final List<CompletionApproval> approvals = new ArrayList<>();
    final List<ProgressComment> comments = new ArrayList<>();

    public ProgressUpdate addUpdate(ProgressUpdate u) {
      updates.add(u);
      return u;
    }

    public List<ProgressUpdate> updates(String taskId) {
      return updates.stream().filter(u -> u.taskId.equals(taskId)).toList().reversed();
    }

    public CompletionApproval addApproval(CompletionApproval a) {
      // tm_completion_approval.update_id is unique
      Rules.check(approvals.stream().noneMatch(x -> x.updateId.equals(a.updateId)), "duplicate");
      approvals.add(a);
      return a;
    }

    public ProgressComment addComment(ProgressComment c) {
      comments.add(c);
      return c;
    }

    public List<ProgressComment> comments(String p) {
      return comments.stream().filter(c -> c.projectId.equals(p)).toList();
    }
  }
}
