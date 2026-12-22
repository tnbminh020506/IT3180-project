package vn.edu.hust.projectmanagement.core.uc02formation;

public interface ITeamMemberReader {
  boolean isApplicationMember(String app, String student);

  boolean isMember(String team, String member);
}
