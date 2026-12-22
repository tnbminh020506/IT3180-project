package vn.edu.hust.projectmanagement.core.uc06review;

import static vn.edu.hust.projectmanagement.core.uc06review.Rules.allow;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.check;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.need;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.now;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReviewSubmissionService {
  private final IReviewRepository repo;
  private final IProjectAccessReader access;

  public ReviewSubmissionService(IReviewRepository repo, IProjectAccessReader access) {
    this.repo = repo;
    this.access = access;
  }

  public record Input(String recipient, Map<String, Double> scores, String comment) {}

  /** One form per teammate; the whole batch is one transaction, so one bad form rejects all. */
  public void submit(String id, List<Input> batch) {
    check(!need(batch).isEmpty(), "Phiếu trống");
    for (var input : batch) save(id, need(input), false);
  }

  public void updateReview(String id, Input input) {
    save(id, need(input), true);
  }

  private void save(String id, Input input, boolean edit) {
    var r = repo.lockRound(id);
    check(access.isActive(r.projectId), "Dự án đã kết thúc");
    var me = access.member(r.projectId);
    var recipient = need(input.recipient());
    var members = access.members(r.projectId);
    allow(
        me != null
            && !me.equals(recipient)
            && members.stream().anyMatch(m -> m.id().equals(recipient)));
    var at = now();
    check(r.receiveForm(at), "Ngoài hạn"); // deadline before anything is accepted
    var form = repo.form(id, me, recipient);
    check((form != null) == edit, "Phiếu trùng hoặc chưa tồn tại");
    ReviewForm.validateCriteria(input.scores(), repo.criteria(id));
    if (!edit) {
      form = new ReviewForm();
      form.roundId = id;
      form.senderId = me;
      form.recipientId = recipient;
    }
    form.comment = input.comment();
    form.sentAt = at;
    repo.saveForm(form, input.scores());
  }
}
