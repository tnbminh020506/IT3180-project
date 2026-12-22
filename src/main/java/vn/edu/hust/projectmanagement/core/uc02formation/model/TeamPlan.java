package vn.edu.hust.projectmanagement.core.uc02formation.model;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.web.server.ResponseStatusException;

public record TeamPlan(
        String id,
        String roundId,
        int version,
        PlanStatus status,
        Instant finalizedAt,
        List<TeamAllocation> allocations) {

    private static final int MAX_TEAM_NAME = 100;

    public TeamPlan {
        allocations = List.copyOf(allocations);
    }

    public static TeamPlan draft(String roundId, List<TeamAllocation> allocations) {
        return new TeamPlan(UUID.randomUUID().toString(), roundId, 0, PlanStatus.DRAFT, null, allocations);
    }

    /** Đổi nhóm của các đăng ký có trong changes. Tên trống nghĩa là chuyển sang danh sách chờ. */
    public TeamPlan adjust(int expectedVersion, Map<String, String> changes) {
        requireDraft(expectedVersion);
        Set<String> known = allocations.stream().map(TeamAllocation::registrationId).collect(Collectors.toSet());
        if (!known.containsAll(changes.keySet())) {
            throw new ResponseStatusException(BAD_REQUEST, "Có đăng ký không thuộc phương án này");
        }
        List<TeamAllocation> adjusted = allocations.stream()
                .map(a -> changes.containsKey(a.registrationId())
                        ? new TeamAllocation(a.registrationId(),
                                cleanName(changes.get(a.registrationId())), a.proposedRole())
                        : a)
                .toList();
        return new TeamPlan(id, roundId, version + 1, status, null, adjusted);
    }

    /** Trả về các lỗi khiến phương án chưa chốt được, rỗng khi hợp lệ. */
    public List<String> validate(MatchingCriteria criteria, List<ParticipationRegistration> registrations) {
        Map<String, ParticipationRegistration> byId = registrations.stream()
                .collect(Collectors.toMap(ParticipationRegistration::id, Function.identity()));
        Set<String> allocated = new HashSet<>();
        for (TeamAllocation allocation : allocations) {
            allocated.add(allocation.registrationId());
        }
        if (allocated.size() != allocations.size() || !allocated.equals(byId.keySet())) {
            return List.of("Danh sách đăng ký đã thay đổi, hãy ghép lại phương án");
        }

        List<String> errors = new ArrayList<>();
        Map<String, List<ParticipationRegistration>> teams = new TreeMap<>();
        Map<String, Set<String>> teamsOfApplication = new LinkedHashMap<>();
        for (TeamAllocation allocation : allocations) {
            ParticipationRegistration registration = byId.get(allocation.registrationId());
            if (!allocation.awaitingMatching()) {
                teams.computeIfAbsent(allocation.proposedTeam(), name -> new ArrayList<>()).add(registration);
            }
            if (registration.applicationId() != null) {
                teamsOfApplication.computeIfAbsent(registration.applicationId(), key -> new HashSet<>())
                        .add(allocation.proposedTeam());
            }
        }
        if (teams.isEmpty()) {
            errors.add("Phương án chưa có nhóm nào");
        }
        teams.forEach((name, members) -> {
            if (members.size() != criteria.size()) {
                errors.add(name + " có " + members.size() + " người, cần " + criteria.size());
            }
            List<String> roles = members.stream().map(ParticipationRegistration::preferredRole).toList();
            criteria.requiredRoles().stream()
                    .filter(role -> !roles.contains(role))
                    .forEach(role -> errors.add(name + " thiếu vai trò " + role));
            if (members.stream().map(ParticipationRegistration::applicationId)
                    .filter(Objects::nonNull).distinct().count() > 1) {
                errors.add(name + " gộp nhiều đơn nhóm khác nhau");
            }
        });
        if (teamsOfApplication.values().stream().anyMatch(names -> names.size() > 1)) {
            errors.add("Thành viên cùng một đơn phải ở cùng nhóm");
        }
        return List.copyOf(errors);
    }

    public TeamPlan finalizeTeams(int expectedVersion, Instant at) {
        requireDraft(expectedVersion);
        return new TeamPlan(id, roundId, version, PlanStatus.FINAL, at, allocations);
    }

    private void requireDraft(int expectedVersion) {
        if (status != PlanStatus.DRAFT) {
            throw new ResponseStatusException(CONFLICT, "Phương án không còn là bản nháp");
        }
        if (version != expectedVersion) {
            throw new ResponseStatusException(CONFLICT, "Phương án đã được sửa, hãy tải lại");
        }
    }

    private static String cleanName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        if (name.strip().length() > MAX_TEAM_NAME) {
            throw new ResponseStatusException(BAD_REQUEST, "Tên nhóm quá dài");
        }
        return name.strip();
    }
}
