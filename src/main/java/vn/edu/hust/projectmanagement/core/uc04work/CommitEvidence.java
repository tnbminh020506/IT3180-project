package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Arrays;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowCommitEvidence")
@Table(name = "tm_commit_evidence")
public class CommitEvidence {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "report_id")
  public String reportId;

  @Column(name = "task_id")
  public String taskId;

  @Column(name = "commit_hash")
  public String commitHash;

  public boolean compareWith(String task) {
    return taskId.equals(task);
  }

  public boolean hasTaskId(String message) {
    return Arrays.asList(need(message).split("[^A-Za-z0-9_-]+")).contains(taskId);
  }
}
