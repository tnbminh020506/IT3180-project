package vn.edu.hust.projectmanagement.core.uc06review;

import java.util.List;

/**
 * Identity, roles and team roster for the signed-in user. Implemented by core/shared together with
 * UC02 (tm_team_member) and UC03 (tm_project); tm_course gives the instructor.
 */
public interface IProjectAccessReader {
  record Member(String id, String studentId, String fullName) {}

  /** tm_team_member.id of the signed-in user in the project's team, or null. */
  String member(String project);

  boolean isInstructor(String project);

  boolean isActive(String project);

  /** Members of the project's team, ordered by id. */
  List<Member> members(String project);
}
