package vn.edu.hust.projectmanagement.core.uc02formation.model;

/** memberId khác studentId. UC03 đến UC07 tham chiếu thành viên bằng id này. */
public record TeamMember(String id, String studentId, String teamRole, String specialty) {

    public static final String LEADER = "LEADER";
    public static final String MEMBER = "MEMBER";
}
