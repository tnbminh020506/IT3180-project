package vn.edu.hust.projectmanagement.core.uc02formation.repository;

import java.time.Instant;
import java.util.List;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Dữ liệu chỉ để hiển thị, ghép từ bảng của UC02 và UC03. Tên trường JSON theo giao diện đang dùng. */
public interface IFormationDirectory {

    Directory load(String roundId);

    List<TopicWindow> findTopicWindows(String courseId);

    record Directory(List<Entry> entries, List<ApplicationEntry> applications, boolean finalized) {
    }

    /** memberId và teamRole là null khi chưa chốt nhóm. */
    @JsonNaming(SnakeCaseStrategy.class)
    record Entry(
            String studentId, String fullName, String applicationId, String preferredRole,
            String preferredTopicId, String preference, String memberId, String teamRole) {
    }

    /** status là trạng thái đăng ký đề tài, null khi chưa chọn đề tài. */
    @JsonNaming(SnakeCaseStrategy.class)
    record ApplicationEntry(
            String id, String name, String senderId, String topicId, String status, String teamId,
            String projectId, String projectStatus, String proposalId, String content, String feedback) {
    }

    record TopicWindow(
            String id, String formationRoundId, Instant openedAt, Instant closedAt, boolean allowProposals) {
    }
}
