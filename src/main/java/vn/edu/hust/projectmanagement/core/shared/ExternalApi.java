package vn.edu.hust.projectmanagement.core.shared;

import java.time.Duration;

public class ExternalApi {
  private ExternalApi() {}

  public static org.springframework.web.client.RestClient client() {
    var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Duration.ofSeconds(3));
    factory.setReadTimeout(Duration.ofSeconds(15));
    return org.springframework.web.client.RestClient.builder().requestFactory(factory).build();
  }
}
