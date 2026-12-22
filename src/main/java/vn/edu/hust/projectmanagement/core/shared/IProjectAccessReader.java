package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import vn.edu.hust.projectmanagement.core.uc02formation.TeamMember;

public interface IProjectAccessReader {
  boolean isInstructor(String project, String user);

  boolean isMember(String project, String user);

  boolean isTeamLeader(String project, String user);

  TeamMember member(String project, String user);

  default void staff(String p, String u) {
    allow(isInstructor(p, u) || isTeamLeader(p, u));
  }
}
