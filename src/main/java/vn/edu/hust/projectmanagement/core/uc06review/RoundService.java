package vn.edu.hust.projectmanagement.core.uc06review;

import static vn.edu.hust.projectmanagement.core.uc06review.Rules.allow;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.check;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.need;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.now;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RoundService {
  private final IReviewRepository repo;
  private final IProjectAccessReader access;

  public RoundService(IReviewRepository repo, IProjectAccessReader access) {
    this.repo = repo;
    this.access = access;
  }

  public record Item(String name, boolean required, double maxScore, Double weight) {}

  public record Window(Instant from, Instant until, List<Item> criteria) {}

  public ReviewRound open(String p, Window w) {
    allow(access.isInstructor(p));
    check(access.isActive(p), "Dự án đã kết thúc");
    check(!need(need(w).criteria()).isEmpty(), "Thiếu tiêu chí");
    var r = new ReviewRound();
    r.open(p, w.from(), w.until(), now());
    var names = new HashSet<String>();
    var items = new ArrayList<Criterion>();
    for (var item : w.criteria()) {
      need(item);
      check(names.add(need(item.name()).strip().toLowerCase(Locale.ROOT)), "Trùng tiêu chí");
      var c = new Criterion();
      c.roundId = r.id;
      c.name = item.name().strip();
      c.required = item.required();
      c.maxScore = item.maxScore();
      c.weight = item.weight() == null ? 1 : item.weight();
      check(c.weight > 0 && Double.isFinite(c.weight), "Sai trọng số");
      check(c.maxScore > 0 && Double.isFinite(c.maxScore), "Sai thang");
      items.add(c);
    }
    repo.addRound(r, items);
    return r;
  }

  private ReviewRound lock(String id) {
    var r = repo.lockRound(id);
    allow(access.isInstructor(r.projectId));
    check(access.isActive(r.projectId), "Dự án đã kết thúc");
    return r;
  }

  /** Ends the submission window early. */
  public void close(String id) {
    lock(id).close(now());
  }

  /** Instructor triggers aggregation once the window is over. */
  public List<ReviewResult> aggregate(String id) {
    var r = lock(id);
    r.markAggregated(now());
    var out =
        ReviewAggregator.aggregate(
            r,
            access.members(r.projectId),
            repo.criteria(id),
            repo.forms(id),
            repo.details(id, null));
    repo.saveResults(out.results(), out.parts());
    return out.results();
  }

  /** Links each member's result to tm_final_review; a member keeps one confirmed result per project. */
  public void confirm(String id) {
    var r = lock(id);
    if ("CONFIRMED".equals(r.status)) return;
    check("AGGREGATED".equals(r.status), "Chưa tổng hợp");
    var rows = repo.results(id);
    var members = access.members(r.projectId);
    check(rows.size() == members.size(), "Thiếu kết quả");
    var at = now();
    var links = new ArrayList<FinalReview>();
    for (var x : rows) {
      check(members.stream().anyMatch(m -> m.id().equals(x.memberId)), "Sai thành viên");
      var prev = repo.finalOf(r.projectId, x.memberId);
      check(prev == null || prev.resultId.equals(x.id), "Đã có bản chốt khác");
      if (prev != null) continue;
      var f = new FinalReview();
      f.projectId = r.projectId;
      f.memberId = x.memberId;
      f.resultId = x.id;
      f.confirmedAt = at;
      links.add(f);
    }
    r.confirm(at); // all checks passed: nothing below can fail half way
    links.forEach(repo::addFinal);
  }
}
