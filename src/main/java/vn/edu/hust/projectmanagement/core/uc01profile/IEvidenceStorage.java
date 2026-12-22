package vn.edu.hust.projectmanagement.core.uc01profile;

public interface IEvidenceStorage {
  String upload(org.springframework.web.multipart.MultipartFile file);

  void discard(String key);
}
