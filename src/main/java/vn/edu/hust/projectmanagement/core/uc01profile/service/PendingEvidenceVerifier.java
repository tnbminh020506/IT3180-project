package vn.edu.hust.projectmanagement.core.uc01profile.service;

import org.springframework.context.annotation.Fallback;
import org.springframework.stereotype.Component;

/** Dùng khi chưa có dịch vụ AI: mọi minh chứng ở trạng thái chờ. Bean khác cùng kiểu sẽ được ưu tiên. */
@Component
@Fallback
public class PendingEvidenceVerifier implements IEvidenceVerifier {

    @Override
    public VerificationResult verify(Evidence evidence) {
        return VerificationResult.PENDING;
    }
}
