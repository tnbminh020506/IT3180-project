package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.List;
import java.util.Set;

/** Chấm mức phù hợp của ứng viên với một đơn. Kết quả chỉ để tham khảo. */
public interface IFitAnalyzer {

    List<FitScore> review(MatchingInput input);

    /** Không chứa tên hoặc mã sinh viên, để có thể gửi cho dịch vụ bên ngoài. */
    record MatchingInput(
            Set<String> currentRoles, Set<String> missingRoles, Set<String> topicIds,
            String additionalCriteria, List<CandidateInput> candidates) {
    }

    record CandidateInput(String registrationId, String role, String topicId, double competency) {
    }

    /** score từ 0 đến 1. */
    record FitScore(String registrationId, double score, String reason) {
    }
}
