package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.time.Instant;
import java.util.Set;

/** Một dòng tm_skill_evidence. */
public record SkillEvidence(
        String id,
        String evidenceType,
        String fileId,
        String description,
        VerificationStatus status,
        Set<String> verifiedSkills,
        Instant verifiedAt) {

    public SkillEvidence {
        verifiedSkills = Set.copyOf(verifiedSkills);
    }

    public boolean isValid() {
        return status == VerificationStatus.VERIFIED;
    }
}
