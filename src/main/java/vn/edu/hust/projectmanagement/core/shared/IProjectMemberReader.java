package vn.edu.hust.projectmanagement.core.shared;

import java.util.List;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamMember;

public interface IProjectMemberReader {
  List<TeamMember> get(String project);
}
