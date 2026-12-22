package vn.edu.hust.projectmanagement.core.uc05progress;

import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.allow;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.check;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.need;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.now;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProgressCommentService {
  private final IProgressRepository repo;
  private final IProjectAccessReader access;

  public ProgressCommentService(IProgressRepository repo, IProjectAccessReader access) {
    this.repo = repo;
    this.access = access;
  }

  /** Only the course instructor comments on progress (UC diagram); the team reads it in view. */
  public ProgressComment comment(String p, String text) {
    allow(access.isInstructor(p));
    check(access.isActive(p), "Dự án đã kết thúc");
    var c = new ProgressComment();
    c.projectId = p;
    c.authorId = access.user();
    c.text = need(text).strip();
    c.at = now();
    return repo.addComment(c);
  }
}
