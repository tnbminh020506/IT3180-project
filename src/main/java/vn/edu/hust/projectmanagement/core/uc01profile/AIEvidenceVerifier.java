package vn.edu.hust.projectmanagement.core.uc01profile;

import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.ExternalApi;

@Profile("!demo")
@Component
public class AIEvidenceVerifier implements IEvidenceVerifier {
  public List<String> verify(org.springframework.web.multipart.MultipartFile file) {
    String url = System.getenv("TEAMMATCH_VERIFIER_URL");
    if (url == null) return null;
    try {
      return ExternalApi.client()
          .post()
          .uri(url)
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .body(file.getBytes())
          .retrieve()
          .body(new org.springframework.core.ParameterizedTypeReference<List<String>>() {});
    } catch (IOException | org.springframework.web.client.RestClientException ex) {
      return null;
    }
  }
}
