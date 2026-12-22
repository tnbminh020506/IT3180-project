package vn.edu.hust.projectmanagement.core.uc02formation.model;

/** Đăng ký cá nhân. applicationId là null khi chưa thuộc đơn nhóm nào. */
public record ParticipationRegistration(
        String id,
        String roundId,
        String studentId,
        String applicationId,
        String preferredTopicId,
        String competencyId,
        String preferredRole,
        String preference) {

    public ParticipationRegistration withPreference(
            String role, String newPreference, String topicId, String newCompetencyId) {
        return new ParticipationRegistration(
                id, roundId, studentId, applicationId, topicId, newCompetencyId, role, newPreference);
    }

    public ParticipationRegistration withApplication(String newApplicationId) {
        return new ParticipationRegistration(id, roundId, studentId, newApplicationId,
                preferredTopicId, competencyId, preferredRole, preference);
    }
}
