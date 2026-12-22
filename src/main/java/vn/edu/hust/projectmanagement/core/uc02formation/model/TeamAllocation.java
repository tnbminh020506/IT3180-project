package vn.edu.hust.projectmanagement.core.uc02formation.model;

/** Phân bổ dự kiến của một đăng ký. proposedTeam là null khi sinh viên đang chờ ghép. */
public record TeamAllocation(String registrationId, String proposedTeam, String proposedRole) {

    public boolean awaitingMatching() {
        return proposedTeam == null;
    }
}
