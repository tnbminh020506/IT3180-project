package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;

public interface ITeamRepository {
  void save(TeamPlan plan, List<ProjectTeam> teams);

  TeamPlan findPlan(String id);

  void saveDraft(TeamPlan plan, List<TeamAllocation> rows);

  void saveCriteria(TeamFormationRound r, int size);

  List<TeamAllocation> allocations(String id);
}
