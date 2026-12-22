package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class CriteriaBasedMatching implements ITeamFormationStrategy {
  public List<TeamAllocation> create(List<ParticipationRegistration> items, int size) {
    var groups = new LinkedHashMap<String, List<ParticipationRegistration>>();
    var free = new ArrayList<ParticipationRegistration>();
    for (var r : items)
      if (r.applicationId == null) free.add(r);
      else groups.computeIfAbsent(r.applicationId, k -> new ArrayList<>()).add(r);
    for (var group : groups.values()) fill(group, free, size);
    while (free.size() >= size) {
      var group = new ArrayList<ParticipationRegistration>();
      fill(group, free, size);
      groups.put(id(), group);
    }
    var output = new ArrayList<TeamAllocation>();
    groups.forEach((name, group) -> group.forEach(r -> output.add(row(r, name))));
    free.forEach(r -> output.add(row(r, null)));
    return output;
  }

  private void fill(
      List<ParticipationRegistration> group, List<ParticipationRegistration> free, int size) {
    while (group.size() < size && !free.isEmpty()) {
      var pick =
          free.stream()
              .filter(r -> group.stream().noneMatch(m -> m.preferredRole.equals(r.preferredRole)))
              .findFirst()
              .orElse(free.getFirst());
      group.add(pick);
      free.remove(pick);
    }
  }

  private TeamAllocation row(ParticipationRegistration r, String name) {
    var a = new TeamAllocation();
    a.registrationId = r.id;
    a.proposedTeam = name;
    a.proposedRole = r.preferredRole;
    return a;
  }
}
