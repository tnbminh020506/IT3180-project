package vn.edu.hust.projectmanagement.core.uc01profile.service;

public interface IEvidenceStorage {

    /** Lưu tệp với tên do hệ thống sinh và trả về mã tệp. */
    String upload(byte[] content);

    void delete(String fileId);
}
