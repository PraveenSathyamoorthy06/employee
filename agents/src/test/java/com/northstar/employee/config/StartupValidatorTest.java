package com.northstar.employee.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * Covers the Phase 0 Work Item 5 startup validator: kill switch, warn-only vs strict, and the
 * local/test profile pin that overrides a configured strict mode.
 */
class StartupValidatorTest {

  @Test
  void disabledSkipsValidationEvenWithBadPaths() {
    ClaudeProperties properties = properties("does-not-exist", false, "strict");
    StartupValidator validator = new StartupValidator(properties, new AppProperties(null), new MockEnvironment());

    assertDoesNotThrow(validator::validate);
  }

  @Test
  void warnOnlyLogsWithoutThrowingOnBadPath() {
    ClaudeProperties properties = properties("does-not-exist", true, "warn-only");
    StartupValidator validator = new StartupValidator(properties, new AppProperties(null), new MockEnvironment());

    assertDoesNotThrow(validator::validate);
  }

  @Test
  void strictModeThrowsOnBadPathWithNoWarnOnlyProfile() {
    ClaudeProperties properties = properties("does-not-exist", true, "strict");
    StartupValidator validator = new StartupValidator(properties, new AppProperties(null), new MockEnvironment());

    assertThrows(IllegalStateException.class, validator::validate);
  }

  @Test
  void testProfilePinsStrictModeToWarnOnly() {
    ClaudeProperties properties = properties("does-not-exist", true, "strict");
    MockEnvironment env = new MockEnvironment();
    env.setActiveProfiles("test");
    StartupValidator validator = new StartupValidator(properties, new AppProperties(null), env);

    assertDoesNotThrow(validator::validate);
  }

  @Test
  void strictModePassesWhenPathsExist() throws Exception {
    Path tempDir = Files.createTempDirectory("startup-validator");
    Path orgFile = Files.writeString(tempDir.resolve("org.md"), "rule\n");
    Path projectFile = Files.writeString(tempDir.resolve("project.md"), "rule\n");

    ClaudeProperties properties =
        new ClaudeProperties(
            null, null, null, orgFile.toString(), projectFile.toString(), null, null,
            new ClaudeProperties.Validation(true, "strict"), null, null);
    StartupValidator validator = new StartupValidator(properties, new AppProperties(null), new MockEnvironment());

    assertDoesNotThrow(validator::validate);
  }

  private ClaudeProperties properties(String orgRulesPath, boolean validationEnabled, String mode) {
    return new ClaudeProperties(
        null, null, null, orgRulesPath, orgRulesPath, null, null,
        new ClaudeProperties.Validation(validationEnabled, mode), null, null);
  }
}
