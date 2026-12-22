package vn.edu.hust.projectmanagement.core.uc06review;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Same routes as ProjectManagementBackend ReviewController. */
@RestController
@RequestMapping("/api")
public class ReviewController {
  private final RoundService rounds;
  private final ReviewSubmissionService submissions;
  private final ReviewQueryService query;

  public ReviewController(
      RoundService rounds, ReviewSubmissionService submissions, ReviewQueryService query) {
    this.rounds = rounds;
    this.submissions = submissions;
    this.query = query;
  }

  @PostMapping("/projects/{p}/reviews")
  public Object open(@PathVariable String p, @RequestBody RoundService.Window data) {
    return rounds.open(p, data);
  }

  @GetMapping("/projects/{p}/reviews")
  public Object list(@PathVariable String p) {
    return query.list(p);
  }

  @GetMapping("/reviews/{id}/form")
  public Object form(@PathVariable String id) {
    return query.myForm(id);
  }

  @PostMapping("/reviews/{id}/form")
  public void submit(
      @PathVariable String id, @RequestBody List<ReviewSubmissionService.Input> batch) {
    submissions.submit(id, batch);
  }

  @PutMapping("/reviews/{id}/form")
  public void revise(@PathVariable String id, @RequestBody ReviewSubmissionService.Input row) {
    submissions.updateReview(id, row);
  }

  @GetMapping("/reviews/{id}")
  public Object view(@PathVariable String id) {
    return query.view(id);
  }

  @PostMapping("/reviews/{id}/close")
  public void close(@PathVariable String id) {
    rounds.close(id);
  }

  @PostMapping("/reviews/{id}/aggregate")
  public Object aggregate(@PathVariable String id) {
    return rounds.aggregate(id);
  }

  @PostMapping("/reviews/{id}/confirm")
  public void confirm(@PathVariable String id) {
    rounds.confirm(id);
  }
}
