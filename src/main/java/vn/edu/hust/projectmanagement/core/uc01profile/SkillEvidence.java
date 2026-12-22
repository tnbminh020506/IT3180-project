package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowSkillEvidence")
@Table(name = "tm_skill_evidence")
public class SkillEvidence {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "profile_id")
  public String profileId;

  @Column(name = "file_id")
  public String fileId;

  @Column(name = "evidence_type")
  public String evidenceType;

  @Column(name = "description")
  public String description;

  @Column(name = "verification_status")
  public String verificationStatus;

  @com.fasterxml.jackson.annotation.JsonRawValue
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "verified_skills")
  public String verifiedSkills;

  @Column(name = "verified_at")
  public Instant verifiedAt;

  public boolean isValid() {
    return "VERIFIED".equals(verificationStatus);
  }

  public void updateDescription(String text) {
    description = text;
  }

  public void recordVerification(List<String> skills) {
    verifiedSkills = json(skills);
    verificationStatus = skills == null ? "PENDING" : skills.isEmpty() ? "REJECTED" : "VERIFIED";
    verifiedAt = skills == null ? null : now();
  }
}
