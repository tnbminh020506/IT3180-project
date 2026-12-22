package vn.edu.hust.projectmanagement.core.uc05progress;

import java.util.List;

public interface IProgressRepository {
  ProgressUpdate addUpdate(ProgressUpdate u);

  /** Newest first. */
  List<ProgressUpdate> updates(String taskId);

  CompletionApproval addApproval(CompletionApproval a);

  ProgressComment addComment(ProgressComment c);

  List<ProgressComment> comments(String project);
}
