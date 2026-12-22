package vn.edu.hust.projectmanagement.core.uc06review;

import static vn.edu.hust.projectmanagement.core.uc06review.Rules.allow;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.uc06review.IProjectAccessReader.Member;

@Service
@Transactional(readOnly = true)
public class ReviewQueryService implements IReviewResultReader {
  private final IReviewRepository repo;
  private final IProjectAccessReader access;

  public ReviewQueryService(IReviewRepository repo, IProjectAccessReader access) {
    this.repo = repo;
    this.access = access;
  }

  public record ReviewFormView(
      ReviewRound round,
      List<Criterion> criteria,
      List<Member> recipients,
      List<ReviewForm> submitted,
      List<ReviewDetail> details) {}

  public List<ReviewRound> list(String p) {
    allow(access.isInstructor(p) || access.member(p) != null);
    return repo.rounds(p);
  }

  /** Criteria, teammates to review and only the caller's own forms and scores. */
  public ReviewFormView myForm(String id) {
    var r = repo.round(id);
    var me = access.member(r.projectId);
    allow(me != null);
    return new ReviewFormView(
        r,
        repo.criteria(id),
        access.members(r.projectId).stream().filter(m -> !m.id().equals(me)).toList(),
        repo.forms(id).stream().filter(f -> f.senderId.equals(me)).toList(),
        repo.details(id, me));
  }

  /** Instructor only: every form, the results and who has not reviewed whom. */
  public Map<String, Object> view(String id) {
    var r = repo.round(id);
    allow(access.isInstructor(r.projectId));
    var forms = repo.forms(id);
    return Map.of(
        "round", r,
        "criteria", repo.criteria(id),
        "forms", forms,
        "scores", repo.details(id, null),
        "results", repo.results(id),
        "parts", repo.criterionResults(id),
        "missing", ReviewAggregator.coverage(access.members(r.projectId), forms).missing());
  }

  public List<ReviewResult> readFinal(String project, Instant at) {
    return repo.finals(project, at);
  }
}
