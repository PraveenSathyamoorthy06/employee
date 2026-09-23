package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Covers the three Phase 1 {@link DefinitionSource} implementations against real temp-dir layouts. */
class DefinitionSourceTest {

  @Test
  void agentDefinitionSourceStripsAgentMdSuffix() throws Exception {
    Path dir = Files.createTempDirectory("agents-dir");
    Files.writeString(dir.resolve("claude.agent.md"), "content");
    Files.writeString(dir.resolve("routing.agent.md"), "content");
    Files.writeString(dir.resolve("README.md"), "not an agent");

    AgentDefinitionSource source = new AgentDefinitionSource(new AppProperties(null), propertiesWithAgentsPath(dir));

    assertEquals(Set.of("claude", "routing"), source.knownNames());
  }

  @Test
  void agentDefinitionSourceCachesAfterFirstLoad() throws Exception {
    // WP1 Architecture Review Must Fix #6: knownNames() must not re-scan disk on every call.
    Path dir = Files.createTempDirectory("agents-cache-dir");
    Files.writeString(dir.resolve("claude.agent.md"), "content");
    AgentDefinitionSource source = new AgentDefinitionSource(new AppProperties(null), propertiesWithAgentsPath(dir));

    assertEquals(Set.of("claude"), source.knownNames());
    Files.writeString(dir.resolve("routing.agent.md"), "content");

    assertEquals(Set.of("claude"), source.knownNames());
  }

  @Test
  void agentDefinitionSourceFailsSafeOnMissingDirectory() {
    AgentDefinitionSource source =
        new AgentDefinitionSource(new AppProperties(null), propertiesWithAgentsPath(Path.of("does-not-exist")));

    assertEquals(Set.of(), source.knownNames());
  }

  @Test
  void modeDefinitionSourceStripsMdSuffix() throws Exception {
    Path dir = Files.createTempDirectory("modes-dir");
    Files.writeString(dir.resolve("execution-mode.md"), "content");
    Files.writeString(dir.resolve("review-mode.md"), "content");

    ModeDefinitionSource source = new ModeDefinitionSource(new AppProperties(null), propertiesWithModesPath(dir));

    assertEquals(Set.of("execution-mode", "review-mode"), source.knownNames());
  }

  @Test
  void modeDefinitionSourceCachesAfterFirstLoad() throws Exception {
    // WP1 Architecture Review Must Fix #6: knownNames() must not re-scan disk on every call.
    Path dir = Files.createTempDirectory("modes-cache-dir");
    Files.writeString(dir.resolve("execution-mode.md"), "content");
    ModeDefinitionSource source = new ModeDefinitionSource(new AppProperties(null), propertiesWithModesPath(dir));

    assertEquals(Set.of("execution-mode"), source.knownNames());
    Files.writeString(dir.resolve("review-mode.md"), "content");

    assertEquals(Set.of("execution-mode"), source.knownNames());
  }

  @Test
  void skillDefinitionSourceListsSubdirectoriesOnly() throws Exception {
    Path dir = Files.createTempDirectory("skills-dir");
    Files.createDirectory(dir.resolve("employee-search"));
    Files.createDirectory(dir.resolve("manager-insights"));
    Files.writeString(dir.resolve("stray-file.md"), "not a skill dir");

    SkillDefinitionSource source = new SkillDefinitionSource(new AppProperties(null), propertiesWithSkillsPath(dir));

    Set<String> names = source.knownNames();
    assertTrue(names.contains("employee-search"));
    assertTrue(names.contains("manager-insights"));
    assertEquals(2, names.size());
  }

  @Test
  void skillDefinitionSourceCachesAfterFirstLoad() throws Exception {
    // WP1 Architecture Review Must Fix #6: knownNames() must not re-scan disk on every call.
    Path dir = Files.createTempDirectory("skills-cache-dir");
    Files.createDirectory(dir.resolve("employee-search"));
    SkillDefinitionSource source = new SkillDefinitionSource(new AppProperties(null), propertiesWithSkillsPath(dir));

    assertEquals(Set.of("employee-search"), source.knownNames());
    Files.createDirectory(dir.resolve("manager-insights"));

    assertEquals(Set.of("employee-search"), source.knownNames());
  }

  private ClaudeProperties propertiesWithAgentsPath(Path path) {
    return withRouter(new ClaudeProperties.Router(null, path.toString(), null, null, 0));
  }

  private ClaudeProperties propertiesWithModesPath(Path path) {
    return withRouter(new ClaudeProperties.Router(null, null, path.toString(), null, 0));
  }

  private ClaudeProperties propertiesWithSkillsPath(Path path) {
    return withRouter(new ClaudeProperties.Router(null, null, null, path.toString(), 0));
  }

  private ClaudeProperties withRouter(ClaudeProperties.Router router) {
    return new ClaudeProperties(null, null, null, null, null, null, null, null, router, null);
  }
}
