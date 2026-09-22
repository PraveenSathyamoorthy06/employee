package com.northstar.employee;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.env.Environment;

@SpringBootApplication
@ComponentScan("com.northstar.employee")
@EnableConfigurationProperties({ClaudeProperties.class, AppProperties.class})
public class EmployeeBackendApplication {

  private static final Logger log = LoggerFactory.getLogger(EmployeeBackendApplication.class);

  public static void main(String[] args) {
    log.info("Starting Employee Backend Service...");
    ConfigurableApplicationContext context =
        SpringApplication.run(EmployeeBackendApplication.class, args);
    Environment env = context.getEnvironment();
    log.info(
        "Employee Backend Service started: port={}, context-path={}, active-profiles={}",
        env.getProperty("server.port", "8080"),
        env.getProperty("server.servlet.context-path", "/"),
        env.getActiveProfiles().length == 0 ? "default" : String.join(",", env.getActiveProfiles()));
  }
}
