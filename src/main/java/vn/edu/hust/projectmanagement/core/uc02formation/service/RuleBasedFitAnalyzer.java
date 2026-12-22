package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.List;
import org.springframework.context.annotation.Fallback;
import org.springframework.stereotype.Component;

/** Dùng khi chưa có dịch vụ LLM. Bean khác cùng kiểu sẽ được ưu tiên. */
@Component
@Fallback
public class RuleBasedFitAnalyzer implements IFitAnalyzer {

    @Override
    public List<FitScore> review(MatchingInput input) {
        return input.candidates().stream().map(candidate -> score(input, candidate)).toList();
    }

    private static FitScore score(MatchingInput input, CandidateInput candidate) {
        boolean missingRole = input.missingRoles().contains(candidate.role());
        boolean newRole = !input.currentRoles().contains(candidate.role());
        boolean sameTopic = candidate.topicId() != null && input.topicIds().contains(candidate.topicId());
        double score = (missingRole ? 0.5 : newRole ? 0.3 : 0)
                + (sameTopic ? 0.2 : 0)
                + 0.3 * candidate.competency();
        String reason = missingRole ? "Bổ sung vai trò bắt buộc còn thiếu"
                : newRole ? "Bổ sung vai trò nhóm chưa có"
                : sameTopic ? "Cùng đề tài quan tâm" : "Trùng vai trò với nhóm";
        return new FitScore(candidate.registrationId(), score, reason);
    }
}
