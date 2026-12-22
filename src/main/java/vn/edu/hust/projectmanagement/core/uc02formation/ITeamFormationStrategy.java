package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;

public interface ITeamFormationStrategy {
  List<TeamAllocation> create(List<ParticipationRegistration> items, int size);
}
