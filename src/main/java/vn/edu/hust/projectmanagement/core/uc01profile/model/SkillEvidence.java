package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.util.Set;

public record SkillEvidence(VerificationStatus status, Set<String> verifiedSkills) {

    public SkillEvidence {
        verifiedSkills = Set.copyOf(verifiedSkills);
    }

    public boolean isValid() {
        return status == VerificationStatus.VERIFIED;
    }
}
