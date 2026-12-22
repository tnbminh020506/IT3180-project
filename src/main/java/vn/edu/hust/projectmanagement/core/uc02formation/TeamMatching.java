package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class TeamMatching {
  private final IFitAnalyzer analyzer;
  private final ITeamFormationStrategy strategy;

  public TeamMatching(IFitAnalyzer analyzer, ITeamFormationStrategy strategy) {
    this.analyzer = analyzer;
    this.strategy = strategy;
  }

  public List<String> suggestCandidates(List<String> input) {
    return analyzer.reviews(input);
  }

  public List<TeamAllocation> allocate(List<ParticipationRegistration> members, int size) {
    return strategy.create(members, size);
  }
}
