package vn.edu.hust.projectmanagement.core.uc05progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowProgressUpdate")
@Table(name = "tm_progress_update")
public class ProgressUpdate {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "task_id")
  public String taskId;

  @Column(name = "updated_by")
  public String updatedBy;

  @Column(name = "reported_status")
  public String reportedStatus;

  @Column(name = "note")
  public String note;

  @Column(name = "result")
  public String result;

  @Column(name = "at")
  public Instant at;

  @Column(name = "percentage")
  public Double percentage;
}
