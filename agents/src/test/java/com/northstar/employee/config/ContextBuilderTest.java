package com.northstar.employee.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContextBuilderTest {

  @Test
  void buildContextIncludesRulesVersionAndSelectedContext() throws Exception {
    Path tempDir = Files.createTempDirectory("context-builder");
    Path orgFile = Files.writeString(tempDir.resolve("org.md"), "shared-rule\nshared-rule\n");
    Path projectFile = Files.writeString(tempDir.resolve("project.md"), "project-rule\n");

    ClaudeProperties properties =
        new ClaudeProperties(
            "claude-opus-5",
            List.of("claude-opus-5"),
            "claude-opus-5",
            orgFile.toString(),
            projectFile.toString(),
            "employee-ai-v1",
            null,
            null,
            null,
            null);

    ContextBuilder builder =
        new ContextBuilder(new ContextLoader(properties, new AppProperties(null)), properties);

    String context = builder.buildContext("Who is the head of Engineering?", "employee-search", "execution");

    assertNotNull(context);
    assertTrue(context.contains("rules-version: employee-ai-v1"));
    assertTrue(context.contains("selected-skill: employee-search"));
    assertTrue(context.contains("selected-mode: execution"));
    assertTrue(context.contains("shared-rule"));
    assertTrue(context.contains("project-rule"));
    assertEquals(1, countOccurrences(context, "shared-rule"));
  }

  @Test
  void buildContextThreadsCorrelationIdIntoPersistedAuditFile() throws Exception {
    Path tempDir = Files.createTempDirectory("context-builder-corr");
    Path orgFile = Files.writeString(tempDir.resolve("org.md"), "shared-rule\n");
    Path projectFile = Files.writeString(tempDir.resolve("project.md"), "project-rule\n");

    ClaudeProperties properties =
        new ClaudeProperties(
            "claude-opus-5",
            List.of("claude-opus-5"),
            "claude-opus-5",
            orgFile.toString(),
            projectFile.toString(),
            "employee-ai-v1",
            null,
            null,
            null,
            null);

    ContextBuilder builder =
        new ContextBuilder(new ContextLoader(properties, new AppProperties(null)), properties);

    String correlationId = "test-correlation-" + java.util.UUID.randomUUID();
    builder.buildContext("Who is the head of Engineering?", "employee-search", "execution", correlationId);

    Path logsDir = Path.of("logs");
    boolean found;
    try (var files = Files.list(logsDir)) {
      found = files
          .filter(p -> p.getFileName().toString().startsWith("final-context-"))
          .anyMatch(p -> {
            try {
              return Files.readString(p).contains("request-id: " + correlationId);
            } catch (Exception e) {
              return false;
            }
          });
    }

    assertTrue(found, "Expected persisted context audit file to contain the caller-supplied correlation ID");
  }

  @Test
  void defaultRulesVersionIsAppliedWhenMissing() {
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);

    assertEquals("employee-ai-v1", properties.rulesVersion());
  }

  private int countOccurrences(String value, String expected) {
    int count = 0;
    int index = 0;
    while ((index = value.indexOf(expected, index)) >= 0) {
      count++;
      index += expected.length();
    }
    return count;
  }
}
