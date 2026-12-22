package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.service.IFitAnalyzer.CandidateInput;
import vn.edu.hust.projectmanagement.core.uc02formation.service.IFitAnalyzer.MatchingInput;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ITeamFormationStrategy.MatchingItem;

/** Đưa ra đề xuất, không ghi dữ liệu và không có quyền chốt. */
@Component
public class TeamMatching {

    private static final Logger log = LoggerFactory.getLogger(TeamMatching.class);

    private final IFitAnalyzer analyzer;
    private final ITeamFormationStrategy strategy;

    public TeamMatching(IFitAnalyzer analyzer, ITeamFormationStrategy strategy) {
        this.analyzer = analyzer;
        this.strategy = strategy;
    }

    public record Candidate(String registrationId, String studentId, String role, double score, String reason) {
    }

    public TeamPlan createPlan(String roundId, List<MatchingItem> items, MatchingCriteria criteria) {
        return TeamPlan.draft(roundId, strategy.create(items, criteria));
    }

    /** Phân tích lỗi thì trả danh sách rỗng, không ảnh hưởng đăng ký. */
    public List<Candidate> suggestCandidates(
            TeamApplication application, MatchingCriteria criteria, List<MatchingItem> items) {
        List<ParticipationRegistration> members = items.stream().map(MatchingItem::registration)
                .filter(r -> application.id().equals(r.applicationId())).toList();
        Map<String, MatchingItem> free = items.stream()
                .filter(item -> item.registration().applicationId() == null)
                .collect(Collectors.toMap(item -> item.registration().id(), Function.identity()));
        if (free.isEmpty() || members.size() >= criteria.size()) {
            return List.of();
        }
        Set<String> roles = members.stream()
                .map(ParticipationRegistration::preferredRole).collect(Collectors.toSet());
        Set<String> missing = new HashSet<>(criteria.requiredRoles());
        missing.removeAll(roles);
        Set<String> topics = members.stream().map(ParticipationRegistration::preferredTopicId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        var input = new MatchingInput(roles, missing, topics, application.additionalCriteria(),
                free.values().stream().map(item -> new CandidateInput(
                        item.registration().id(), item.registration().preferredRole(),
                        item.registration().preferredTopicId(), item.competency())).toList());
        try {
            return analyzer.review(input).stream()
                    // Dịch vụ ngoài có thể trả về mã không tồn tại.
                    .filter(fit -> free.containsKey(fit.registrationId()))
                    .map(fit -> {
                        ParticipationRegistration r = free.get(fit.registrationId()).registration();
                        return new Candidate(r.id(), r.studentId(), r.preferredRole(), fit.score(), fit.reason());
                    })
                    .sorted(Comparator.comparingDouble(Candidate::score).reversed()
                            .thenComparing(Candidate::studentId))
                    .toList();
        } catch (RuntimeException e) {
            log.warn("Không phân tích được ứng viên, trả danh sách rỗng", e);
            return List.of();
        }
    }
}
