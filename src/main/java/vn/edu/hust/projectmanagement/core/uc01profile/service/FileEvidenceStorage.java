package vn.edu.hust.projectmanagement.core.uc01profile.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FileEvidenceStorage implements IEvidenceStorage {

    private final Path directory;

    public FileEvidenceStorage(@Value("${teammatch.evidence-dir:data/evidence}") Path directory) {
        this.directory = directory;
    }

    @Override
    public String upload(byte[] content) {
        String fileId = UUID.randomUUID().toString();
        try {
            Files.createDirectories(directory);
            Files.write(directory.resolve(fileId), content, StandardOpenOption.CREATE_NEW);
            return fileId;
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được tệp minh chứng", e);
        }
    }

    @Override
    public void delete(String fileId) {
        try {
            Files.deleteIfExists(directory.resolve(UUID.fromString(fileId).toString()));
        } catch (IOException e) {
            throw new UncheckedIOException("Không xóa được tệp minh chứng", e);
        }
    }
}
