package vn.edu.hust.projectmanagement.core.uc01profile;

import java.util.List;

public interface IEvidenceVerifier {
  List<String> verify(org.springframework.web.multipart.MultipartFile file);
}
