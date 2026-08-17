package com.northstar.employee.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

  private static final Logger log = LoggerFactory.getLogger(CorsConfig.class);

  private static final String[] ALLOWED_ORIGINS = {
		  "http://localhost:5173", "http://localhost:5174", "http://localhost:3000", "http://localhost:8000"
  };

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    log.info("Configuring CORS mappings for /api/** with allowed origins: {}",
        (Object) ALLOWED_ORIGINS);
    registry.addMapping("/api/**")
        .allowedOrigins(ALLOWED_ORIGINS)
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("*")
        .allowCredentials(true)
        .maxAge(3600);
    log.debug("CORS mapping registered: allowedMethods=[GET, POST, PUT, DELETE, OPTIONS], "
        + "allowCredentials=true, maxAge=3600s");
  }
}
