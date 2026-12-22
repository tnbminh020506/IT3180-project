package vn.edu.hust.projectmanagement.core.uc01profile.service;

import java.util.List;
import java.util.Set;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;

/** Xác minh một minh chứng chứng minh được kỹ năng nào. Bản dùng AI thay thế bean mặc định. */
public interface IEvidenceVerifier {

    VerificationResult verify(Evidence evidence);

    record Evidence(byte[] content, String contentType, String description, List<String> declaredSkills) {
    }

    record VerificationResult(VerificationStatus status, Set<String> verifiedSkills) {

        public static final VerificationResult PENDING =
                new VerificationResult(VerificationStatus.PENDING, Set.of());

        public VerificationResult {
            verifiedSkills = Set.copyOf(verifiedSkills);
            if ((status == VerificationStatus.VERIFIED) == verifiedSkills.isEmpty()) {
                throw new IllegalArgumentException("Chỉ minh chứng VERIFIED có kỹ năng, và phải có ít nhất một");
            }
        }
    }
}
