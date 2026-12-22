package vn.edu.hust.projectmanagement.core.uc05progress;

/**
 * Identity and project roles for the signed-in user. Implemented by core/shared together with
 * UC02 (tm_team_member) and UC03 (tm_project); tm_course gives instructor and manager.
 */
public interface IProjectAccessReader {
  /** tm_user.id of the signed-in user. */
  String user();

  /** tm_team_member.id of the signed-in user in the project's team, or null. */
  String member(String project);

  boolean isTeamLeader(String project, String member);

  boolean isInstructor(String project);

  boolean isManager(String project);

  boolean isActive(String project);
}
