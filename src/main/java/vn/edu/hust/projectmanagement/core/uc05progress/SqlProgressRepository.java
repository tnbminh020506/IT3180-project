package vn.edu.hust.projectmanagement.core.uc05progress;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class SqlProgressRepository implements IProgressRepository {
  @PersistenceContext private EntityManager em;

  public ProgressUpdate addUpdate(ProgressUpdate u) {
    em.persist(u);
    return u;
  }

  public List<ProgressUpdate> updates(String taskId) {
    return em.createQuery(
            "from RowProgressUpdate where taskId=?1 order by at desc", ProgressUpdate.class)
        .setParameter(1, taskId)
        .getResultList();
  }

  public CompletionApproval addApproval(CompletionApproval a) {
    em.persist(a);
    return a;
  }

  public ProgressComment addComment(ProgressComment c) {
    em.persist(c);
    return c;
  }

  public List<ProgressComment> comments(String project) {
    return em.createQuery(
            "from RowProgressComment where projectId=?1 order by at", ProgressComment.class)
        .setParameter(1, project)
        .getResultList();
  }
}
