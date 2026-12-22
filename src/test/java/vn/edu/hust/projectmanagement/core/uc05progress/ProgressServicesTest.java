package vn.edu.hust.projectmanagement.core.uc05progress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;
import vn.edu.hust.projectmanagement.core.uc05progress.TaskUpdateService.Update;

class ProgressServicesTest {
  Fakes.Tasks tasks;
  Fakes.Access access;
  Fakes.Repo repo;
  TaskUpdateService updates;
  CompletionApprovalService approval;
  ProgressQueryService query;
  ProgressCommentService comments;
  final Instant later = Instant.now().plusSeconds(7 * 86400);

  @BeforeEach
  void setUp() {
    tasks = new Fakes.Tasks();
    access = new Fakes.Access();
    repo = new Fakes.Repo();
    access.members.put("an", "mA"); // leader
    access.members.put("binh", "mB");
    access.leaders.add("mA");
    updates = new TaskUpdateService(repo, tasks, access);
    approval = new CompletionApprovalService(repo, tasks, access);
    query = new ProgressQueryService(repo, tasks, access);
    comments = new ProgressCommentService(repo, access);
  }

  static void status(HttpStatus expected, Runnable action) {
    var e = assertThrows(ResponseStatusException.class, action::run);
    assertEquals(expected, e.getStatusCode());
  }

  ProgressUpdate done(String user, String task, int version) {
    access.as(user);
    var out = updates.record(task, version, new Update("DONE", "xong", "link", 100.0));
    return (ProgressUpdate) out.get("update");
  }

  @Test
  void assigneeUpdatesAndDoneWaitsForApproval() {
    tasks.add("t1", "p", later, "mB");
    access.as("binh");
    var out = updates.record("t1", 0, new Update("IN_PROGRESS", null, null, 40.0));
    assertEquals("OPEN", ((TaskState) out.get("task")).approvalStatus());
    assertEquals(1, ((TaskState) out.get("task")).version());
    done("binh", "t1", 1);
    assertEquals("PENDING", tasks.find("t1").approvalStatus());
    assertEquals(2, repo.updates.size());
  }

  @Test
  void onlyTheAcceptedActiveAssigneeMayUpdate() {
    tasks.add("t1", "p", later, "mB");
    status(HttpStatus.FORBIDDEN, () -> done("an", "t1", 0)); // leader is not the assignee
    status(HttpStatus.FORBIDDEN, () -> done("outsider", "t1", 0));
    tasks.current.put("t1", new ITaskProgressPort.Assignment("mB", null, null));
    status(HttpStatus.FORBIDDEN, () -> done("binh", "t1", 0)); // not accepted
    tasks.current.put("t1", new ITaskProgressPort.Assignment("mB", later, later));
    status(HttpStatus.FORBIDDEN, () -> done("binh", "t1", 0)); // assignment finished
    assertTrue(repo.updates.isEmpty());
  }

  @Test
  void rejectsBadStatusPercentageAndStaleVersion() {
    tasks.add("t1", "p", later, "mB");
    access.as("binh");
    status(HttpStatus.CONFLICT, () -> updates.record("t1", 0, new Update("FINISHED", null, null, null)));
    status(HttpStatus.CONFLICT, () -> updates.record("t1", 0, new Update("DONE", null, null, 101.0)));
    status(HttpStatus.CONFLICT, () -> updates.record("t1", 0, new Update("DONE", null, null, -1.0)));
    status(HttpStatus.BAD_REQUEST, () -> updates.record("t1", 0, new Update(null, null, null, null)));
    status(HttpStatus.CONFLICT, () -> updates.record("t1", 5, new Update("DONE", null, null, null)));
    assertTrue(repo.updates.isEmpty());
  }

  @Test
  void leaderApprovesOnlyTheLatestPendingUpdate() {
    tasks.add("t1", "p", later, "mB");
    var first = done("binh", "t1", 0);
    var second = done("binh", "t1", 1);
    access.as("binh");
    status(HttpStatus.FORBIDDEN, () -> approval.approve("t1", 2, second.id)); // same as old test: b gets 403
    access.as("an");
    status(HttpStatus.CONFLICT, () -> approval.approve("t1", 2, first.id)); // not the latest
    var t = approval.approve("t1", 2, second.id);
    assertEquals("APPROVED", t.approvalStatus());
    assertEquals("mA", repo.approvals.getFirst().leaderId);
    status(HttpStatus.CONFLICT, () -> approval.approve("t1", 3, second.id)); // approved is final
    access.as("binh");
    status(HttpStatus.CONFLICT, () -> updates.record("t1", 3, new Update("IN_PROGRESS", null, null, null)));
  }

  @Test
  void cannotApproveATaskThatIsNotDone() {
    tasks.add("t1", "p", later, "mB");
    access.as("binh");
    var u = (ProgressUpdate) updates.record("t1", 0, new Update("IN_PROGRESS", null, null, 50.0)).get("update");
    access.as("an");
    status(HttpStatus.CONFLICT, () -> approval.approve("t1", 1, u.id));
  }

  @Test
  void leaderMayApproveOwnTaskAsInOldCode() {
    tasks.add("t1", "p", later, "mA");
    var u = done("an", "t1", 0);
    assertEquals("APPROVED", approval.approve("t1", 1, u.id).approvalStatus());
  }

  @Test
  void summaryCountsCompletedAndOverdue() {
    var past = Instant.now().minusSeconds(3600);
    tasks.add("late", "p", past, "mB");
    tasks.add("ok", "p", later, "mB");
    tasks.add("doneLate", "p", past, "mB");
    var u = done("binh", "doneLate", 0);
    access.as("an");
    approval.approve("doneLate", 1, u.id);
    var s = query.read("p", Instant.now());
    assertEquals(3, s.total());
    assertEquals(1, s.completed());
    assertEquals("late", s.overdue().getFirst().id()); // approved task is never overdue
    assertEquals(1, s.overdue().size());
    assertEquals(1.0 / 3, s.approvedRatio(), 1e-12);
  }

  @Test
  void viewPermissionsFollowTheUcMatrix() {
    tasks.add("t1", "p", later, "mB");
    for (var u : new String[] {"an", "binh", "gv", "ql"}) {
      access.as(u);
      assertTrue(query.view("p").containsKey("summary"));
    }
    access.as("outsider");
    status(HttpStatus.FORBIDDEN, () -> query.view("p"));
  }

  @Test
  void onlyInstructorCommentsAndTeamReadsIt() {
    access.as("an");
    status(HttpStatus.FORBIDDEN, () -> comments.comment("p", "x")); // leader cannot comment
    access.as("ql");
    status(HttpStatus.FORBIDDEN, () -> comments.comment("p", "x"));
    access.as("gv");
    status(HttpStatus.BAD_REQUEST, () -> comments.comment("p", "  "));
    var c = comments.comment("p", "  Cần đẩy nhanh tuần 3 ");
    assertEquals("gv", c.authorId);
    assertEquals("Cần đẩy nhanh tuần 3", c.text);
    access.active = false;
    status(HttpStatus.CONFLICT, () -> comments.comment("p", "muộn"));
    access.as("binh");
    assertEquals(1, ((java.util.List<?>) query.view("p").get("comments")).size());
  }

  @Test
  void myTasksPendingAndHistory() {
    tasks.add("t1", "p", later, "mB");
    tasks.add("t2", "p", later, "mA");
    var u = done("binh", "t1", 0);
    access.as("binh");
    assertEquals(1, query.myTasks("p").size());
    status(HttpStatus.FORBIDDEN, () -> query.pendingApprovals("p"));
    access.as("an");
    var pending = query.pendingApprovals("p");
    assertEquals(1, pending.size());
    assertEquals(u.id, ((ProgressUpdate) pending.getFirst().get("latest")).id);
    Map<String, Object> h = query.history("t1");
    assertEquals(1, ((java.util.List<?>) h.get("updates")).size());
    access.as("outsider");
    status(HttpStatus.FORBIDDEN, () -> query.history("t1"));
    status(HttpStatus.NOT_FOUND, () -> query.history("missing"));
  }
}
