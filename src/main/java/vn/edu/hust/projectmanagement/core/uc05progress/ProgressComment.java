package vn.edu.hust.projectmanagement.core.uc05progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowProgressComment")
@Table(name = "tm_progress_comment")
public class ProgressComment {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "project_id")
  public String projectId;

  @Column(name = "author_id")
  public String authorId;

  @Column(name = "text")
  public String text;

  @Column(name = "at")
  public Instant at;
}
