package vn.edu.hust.projectmanagement.core.uc02formation.model;

import java.util.List;

public record ProjectTeam(
        String id,
        String roundId,
        String planId,
        String applicationId,
        String name,
        String status,
        List<TeamMember> members) {

    public static final String ACTIVE = "ACTIVE";

    public ProjectTeam {
        members = List.copyOf(members);
    }

    public boolean hasMember(String studentId) {
        return members.stream().anyMatch(member -> member.studentId().equals(studentId));
    }

    public boolean hasLeader() {
        return members.stream().anyMatch(member -> TeamMember.LEADER.equals(member.teamRole()));
    }
}
