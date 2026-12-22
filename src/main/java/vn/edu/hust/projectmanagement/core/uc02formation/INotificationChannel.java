package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;

public interface INotificationChannel {
  void notifyResults(TeamPlan plan, List<TeamAllocation> rows);
}
