package vn.edu.hust.projectmanagement.core.uc05progress;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Routes kept from ProjectManagementBackend WorkController. GET /projects/{p}/tasks?filter=mine|pending
 * and GET /tasks/{id} stay in UC04's controller and call ProgressQueryService (see uc05-api.md).
 */
@RestController
@RequestMapping("/api")
public class ProgressController {
  private final TaskUpdateService updates;
  private final CompletionApprovalService approval;
  private final ProgressQueryService query;
  private final ProgressCommentService comments;

  public ProgressController(
      TaskUpdateService updates,
      CompletionApprovalService approval,
      ProgressQueryService query,
      ProgressCommentService comments) {
    this.updates = updates;
    this.approval = approval;
    this.query = query;
    this.comments = comments;
  }

  @PostMapping("/tasks/{id}/updates")
  public Object update(
      @PathVariable String id, @RequestParam int version, @RequestBody TaskUpdateService.Update data) {
    return updates.record(id, version, data);
  }

  @PostMapping("/tasks/{id}/approve")
  public Object approve(
      @PathVariable String id, @RequestParam int version, @RequestParam String updateId) {
    return approval.approve(id, version, updateId);
  }

  @GetMapping("/projects/{p}/progress")
  public Object progress(@PathVariable String p) {
    return query.view(p);
  }

  @PostMapping("/projects/{p}/comments")
  public Object comment(@PathVariable String p, @RequestBody String text) {
    return comments.comment(p, text);
  }
}
