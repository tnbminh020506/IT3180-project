package vn.edu.hust.projectmanagement.core.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Profile("!demo & !local-ui")
public class FrontendCors implements WebMvcConfigurer {
  @Value("${TEAMMATCH_FRONTEND_ORIGIN:}")
  private String origin;

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    if (!origin.isBlank() && !origin.contains("*")) {
      registry
          .addMapping("/api/**")
          .allowedOrigins(origin)
          .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE")
          .allowedHeaders("Authorization", "Content-Type");
    }
  }
}
