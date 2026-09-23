package com.northstar.employee.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Covers the Phase 0 Work Item 1 getOrgRules() fix: directory paths under claude.org-rules-path
 * silently returned "" before the fix; the flag-gated fix aggregates directory content instead.
 */
class ContextLoaderTest {

  @Test
  void getOrgRulesReturnsEmptyForDirectoryWhenFlagDisabled() throws Exception {
    Path dir = Files.createTempDirectory("org-rules");
    Files.writeString(dir.resolve("rule.md"), "some-rule\n");

    ClaudeProperties properties =
        new ClaudeProperties(
            null, null, null, dir.toString(), null, null, new ClaudeProperties.OrgRules(false), null, null, null);
    ContextLoader loader = new ContextLoader(properties, new AppProperties(null));

    assertEquals("", loader.getOrgRules());
  }

  @Test
  void getOrgRulesAggregatesDirectoryContentWhenFlagEnabled() throws Exception {
    Path dir = Files.createTempDirectory("org-rules-enabled");
    Files.writeString(dir.resolve("a.md"), "rule-a\n");
    Files.writeString(dir.resolve("b.md"), "rule-b\n");

    ClaudeProperties properties =
        new ClaudeProperties(
            null, null, null, dir.toString(), null, null, new ClaudeProperties.OrgRules(true), null, null, null);
    ContextLoader loader = new ContextLoader(properties, new AppProperties(null));

    String result = loader.getOrgRules();
    assertTrue(result.contains("rule-a"));
    assertTrue(result.contains("rule-b"));
  }

  @Test
  void getOrgRulesStillLoadsPlainFileWhenFlagEnabled() throws Exception {
    Path tempDir = Files.createTempDirectory("org-rules-file");
    Path file = Files.writeString(tempDir.resolve("org.md"), "file-rule\n");

    ClaudeProperties properties =
        new ClaudeProperties(
            null, null, null, file.toString(), null, null, new ClaudeProperties.OrgRules(true), null, null, null);
    ContextLoader loader = new ContextLoader(properties, new AppProperties(null));

    assertTrue(loader.getOrgRules().contains("file-rule"));
  }
}
