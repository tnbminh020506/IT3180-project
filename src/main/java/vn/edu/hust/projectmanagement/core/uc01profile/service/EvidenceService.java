package vn.edu.hust.projectmanagement.core.uc01profile.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONTENT_TOO_LARGE;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;
import vn.edu.hust.projectmanagement.core.uc01profile.repository.IProfileRepository;
import vn.edu.hust.projectmanagement.core.uc01profile.service.IEvidenceVerifier.Evidence;
import vn.edu.hust.projectmanagement.core.uc01profile.service.IEvidenceVerifier.VerificationResult;

@Service
public class EvidenceService {

    public static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final int MAX_DESCRIPTION_LENGTH = 500;
    private static final byte[] PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final Logger log = LoggerFactory.getLogger(EvidenceService.class);

    private final IProfileRepository profiles;
    private final ProfileService profileService;
    private final CompetencyRefresher competencies;
    private final IEvidenceStorage storage;
    private final IEvidenceVerifier verifier;
    private final TransactionOperations transaction;
    private final Clock clock = Clock.systemUTC();

    public EvidenceService(
            IProfileRepository profiles,
            ProfileService profileService,
            CompetencyRefresher competencies,
            IEvidenceStorage storage,
            IEvidenceVerifier verifier,
            TransactionOperations transaction) {
        this.profiles = profiles;
        this.profileService = profileService;
        this.competencies = competencies;
        this.storage = storage;
        this.verifier = verifier;
        this.transaction = transaction;
    }

    /** Lưu tệp và xác minh trước khi mở giao dịch, để không giữ kết nối database trong lúc chờ dịch vụ ngoài. */
    public SkillEvidence addEvidence(String userId, byte[] content, String description) {
        String studentId = profileService.requireStudent(userId);
        String contentType = checkContent(content);
        String note = description == null || description.isBlank() ? null : description.strip();
        if (note != null && note.length() > MAX_DESCRIPTION_LENGTH) {
            throw new ResponseStatusException(BAD_REQUEST, "Mô tả quá dài");
        }

        String fileId = storage.upload(content);
        try {
            VerificationResult result = verify(studentId, content, contentType, note);
            Instant at = clock.instant();
            SkillEvidence evidence = new SkillEvidence(
                    UUID.randomUUID().toString(), "OTHER", fileId, note, result.status(),
                    result.verifiedSkills(), result.status() == VerificationStatus.PENDING ? null : at);
            transaction.executeWithoutResult(status -> {
                String profileId = profileService.getOrCreate(studentId, at).profileId();
                profiles.addEvidence(profileId, evidence);
                competencies.refreshAll(studentId, profileId, at);
            });
            return evidence;
        } catch (RuntimeException e) {
            deleteQuietly(fileId, e);
            throw e;
        }
    }

    private VerificationResult verify(String studentId, byte[] content, String contentType, String note) {
        var skills = profiles.findByStudentId(studentId).orElse(StudentProfile.EMPTY).skills();
        try {
            return verifier.verify(new Evidence(content, contentType, note, skills));
        } catch (RuntimeException e) {
            log.warn("Không xác minh được minh chứng, giữ trạng thái chờ", e);
            return VerificationResult.PENDING;
        }
    }

    private void deleteQuietly(String fileId, RuntimeException cause) {
        try {
            storage.delete(fileId);
        } catch (RuntimeException e) {
            cause.addSuppressed(e);
        }
    }

    /** Nhận loại tệp theo nội dung vì tên và header do người dùng gửi. */
    private static String checkContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw new ResponseStatusException(BAD_REQUEST, "Cần chọn tệp minh chứng");
        }
        if (content.length > MAX_BYTES) {
            throw new ResponseStatusException(CONTENT_TOO_LARGE, "Tệp vượt quá 8 MB");
        }
        if (startsWith(content, PDF)) {
            return "application/pdf";
        }
        if (startsWith(content, PNG)) {
            return "image/png";
        }
        if (startsWith(content, JPEG)) {
            return "image/jpeg";
        }
        throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE, "Chỉ nhận tệp PDF, PNG hoặc JPEG");
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        return content.length >= prefix.length
                && Arrays.equals(content, 0, prefix.length, prefix, 0, prefix.length);
    }
}
