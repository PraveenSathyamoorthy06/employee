package com.northstar.employee.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Closes the Phase 0 discovery's "Needs Verification" gap: confirms the YAML list under
 * {@code claude.models} in application.yml binds to the full set of configured models, and that
 * {@code claude.router-model} preserves RouterService's pre-Phase-0 default when left unset.
 */
class ClaudePropertiesTest {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(TestConfig.class)
          .withPropertySource(
              new org.springframework.boot.env.YamlPropertySourceLoader()
                  .load(
                      "application",
                      new org.springframework.core.io.ClassPathResource("application.yml"))
                  .get(0));

  @Test
  void modelsListBindsAllConfiguredValues() {
    contextRunner.run(
        context -> {
          ClaudeProperties properties = context.getBean(ClaudeProperties.class);
          assertEquals(
              List.of("claude-opus-5", "claude-sonnet-5", "claude-fable-5", "claude-haiku-4-5-20251001"),
              properties.models());
        });
  }

  @Test
  void routerModelDefaultsToLegacyEnvVarOrHardcodedFallbackWhenUnset() {
    String expected = System.getenv().getOrDefault("CLAUDE_MODEL", "claude-opus-5");
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);
    assertEquals(expected, properties.routerModel());
  }

  @Test
  void routerModelExplicitOverrideWins() {
    ClaudeProperties properties =
        new ClaudeProperties(null, null, "claude-sonnet-5", null, null, null, null, null, null, null);
    assertTrue(properties.routerModel().equals("claude-sonnet-5"));
  }

  @Test
  void validationDefaultsToEnabledWarnOnlyWhenUnset() {
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);
    assertTrue(properties.validation().enabled());
    assertEquals("warn-only", properties.validation().mode());
  }

  @Test
  void validationModeBindsFromApplicationYml() {
    contextRunner.run(
        context -> {
          ClaudeProperties properties = context.getBean(ClaudeProperties.class);
          assertTrue(properties.validation().enabled());
          assertEquals("warn-only", properties.validation().mode());
        });
  }

  @Test
  void routerDefaultsPreserveHardcodedPreP1Values() {
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);
    assertEquals("../.claude/prompts/intent-router-system.txt", properties.router().promptPath());
    assertEquals("../.claude/agents", properties.router().agentsPath());
    assertEquals("../.claude/modes", properties.router().modesPath());
    assertEquals("../.claude/skills", properties.router().skillsPath());
    assertEquals(0.75, properties.router().confidenceThreshold());
  }

  @Test
  void routerConfidenceThresholdExplicitOverrideWins() {
    ClaudeProperties.Router router = new ClaudeProperties.Router(null, null, null, null, 0.9);
    assertEquals(0.9, router.confidenceThreshold());
  }

  @Configuration
  @EnableConfigurationProperties(ClaudeProperties.class)
  static class TestConfig {}
}
