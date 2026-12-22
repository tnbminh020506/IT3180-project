package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.projectmanagement.core.shared.IProjectAccessReader;
import vn.edu.hust.projectmanagement.core.shared.IProjectMemberReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc05progress.ProgressQueryService;

@Profile("!demo")
@RestController
@RequestMapping("/api")
public class WorkController {
  private final PlanningService plans;
  private final TaskAssignmentService assignment;
  private final ReportSubmissionService submission;
  private final ReportReviewService reports;
  private final ProgressQueryService progressQuery;
  private final IProjectAccessReader access;
  private final IProjectMemberReader members;
  private final Identity actor;

  public WorkController(
      PlanningService plans,
      TaskAssignmentService assignment,
      ReportSubmissionService submission,
      ReportReviewService reports,
      ProgressQueryService progressQuery,
      IProjectAccessReader access,
      IProjectMemberReader members,
      Identity actor) {
    this.plans = plans;
    this.assignment = assignment;
    this.submission = submission;
    this.reports = reports;
    this.progressQuery = progressQuery;
    this.access = access;
    this.members = members;
    this.actor = actor;
  }

  @GetMapping("/projects/{p}/members")
  public Object members(@PathVariable String p) {
    var u = actor.user();
    allow(access.isMember(p, u) || access.isInstructor(p, u));
    return members.get(p);
  }

  @PostMapping("/projects/{p}/tasks")
  public Object create(@PathVariable String p, @RequestBody PlanningService.Info item) {
    return plans.create(p, item);
  }

  @GetMapping("/projects/{p}/tasks")
  public Object list(@PathVariable String p, @RequestParam(defaultValue = "mine") String filter) {
    return switch (filter) {
      case "available" -> assignment.listAvailableTasks(p);
      case "pending" -> progressQuery.pendingApprovals(p);
      case "all" -> plans.viewPlan(p);
      default -> assignment.myTasks(p);
    };
  }

  @GetMapping("/tasks/{id}")
  public Object task(@PathVariable String id) {
    return progressQuery.history(id);
  }

  @PutMapping("/tasks/{id}")
  public Object edit(
      @PathVariable String id, @RequestParam int version, @RequestBody PlanningService.Info item) {
    return plans.edit(id, version, item);
  }

  @DeleteMapping("/tasks/{id}")
  public void delete(@PathVariable String id, @RequestParam int version) {
    plans.handleDeletionRequest(id, version);
  }

  @PostMapping("/tasks/{id}/claim")
  public Object claim(@PathVariable String id, @RequestParam int version) {
    return assignment.claimTask(id, version);
  }

  @PostMapping("/tasks/{id}/assign")
  public Object assign(
      @PathVariable String id, @RequestParam int version, @RequestParam String member) {
    return assignment.assign(id, version, member);
  }

  @PostMapping("/tasks/{id}/accept")
  public Object accept(@PathVariable String id, @RequestParam int version) {
    return assignment.receive(id, version);
  }

  @GetMapping("/tasks/{id}/reports")
  public Object reports(@PathVariable String id) {
    return reports.viewReport(id);
  }

  @PostMapping("/tasks/{id}/reports")
  public Object submit(
      @PathVariable String id, @RequestBody ReportSubmissionService.Submission data) {
    return submission.submit(id, data);
  }

  @PutMapping("/reports/{id}")
  public Object revise(
      @PathVariable String id, @RequestBody ReportSubmissionService.Submission data) {
    return submission.edit(id, data);
  }

  @GetMapping("/reports/{id}/comments")
  public Object feedback(@PathVariable String id) {
    return reports.getComments(id);
  }

  @PostMapping("/reports/{id}/comments")
  public Object feedback(@PathVariable String id, @RequestBody String text) {
    return reports.comment(id, text);
  }

  @PostMapping("/reports/{id}/decision")
  public Object decision(@PathVariable String id, @RequestParam boolean approved) {
    return reports.approve(id, approved);
  }
}
