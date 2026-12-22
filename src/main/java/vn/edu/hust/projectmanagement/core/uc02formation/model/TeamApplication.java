package vn.edu.hust.projectmanagement.core.uc02formation.model;

/** Đơn nhóm. senderId là người đại diện, null khi người đại diện đã rời đơn. */
public record TeamApplication(String id, String roundId, String senderId, String additionalCriteria) {
}
