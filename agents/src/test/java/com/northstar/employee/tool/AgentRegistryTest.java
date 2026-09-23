package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.model.AgentDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Phase 2 WP1 Gate 1: {@link AgentRegistry} against both a fixture tree and the real {@code .claude/agents}. */
class AgentRegistryTest {

  private static final Set<String> EXPECTED_REAL_AGENTS =
      Set.of(
          "architecture", "claude", "config", "governance", "prompt", "review", "routing", "runtime",
          "security", "skill", "synthesiser", "tool");

  @Test
  void loadsRealAgentTreeKeyedByFrontMatterName() {
    AgentRegistry registry = new AgentRegistry(new AppProperties(null), defaultProperties());

    List<AgentDefinition> agents = registry.findAll();

    Set<String> names = agents.stream().map(AgentDefinition::name).collect(Collectors.toSet());
    assertEquals(EXPECTED_REAL_AGENTS, names);
  }

  @Test
  void parsesDelegatesToAndHandoffFromForArchitectureAgent() {
    AgentRegistry registry = new AgentRegistry(new AppProperties(null), defaultProperties());

    Optional<AgentDefinition> architecture = registry.findByName("architecture");

    assertTrue(architecture.isPresent());
    assertEquals(
        List.of("runtime", "config", "governance", "prompt", "skill", "synthesiser"),
        architecture.get().delegatesTo());
    assertTrue(architecture.get().handoffFrom().isEmpty());
  }

  @Test
  void handoffFromIsParsedForNonRootAgent() {
    AgentRegistry registry = new AgentRegistry(new AppProperties(null), defaultProperties());

    Optional<AgentDefinition> claudeAgent = registry.findByName("claude");

    assertTrue(claudeAgent.isPresent());
    assertEquals(List.of("runtime"), claudeAgent.get().handoffFrom());
    assertTrue(claudeAgent.get().delegatesTo().isEmpty());
  }

  @Test
  void isDefaultDefaultsFalseWhenFrontMatterOmitsIt() {
    AgentRegistry registry = new AgentRegistry(new AppProperties(null), defaultProperties());

    assertTrue(registry.findAll().stream().noneMatch(AgentDefinition::isDefault));
  }

  @Test
  void findByNameIsUnknownForNonExistentAgent() {
    AgentRegistry registry = new AgentRegistry(new AppProperties(null), defaultProperties());

    assertTrue(registry.findByName("does-not-exist").isEmpty());
  }

  @Test
  void findsAllAgainstFixtureDirectoryAndIgnoresNonAgentFiles() throws Exception {
    Path dir = Files.createTempDirectory("agents-fixture");
    Files.writeString(
        dir.resolve("widget.agent.md"),
        "---\nname: widget\ntype: agent\ndescription: test\ndelegates_to: [helper]\n---\nbody");
    Files.writeString(dir.resolve("README.md"), "not an agent");

    AgentRegistry registry = new AgentRegistry(new AppProperties(null), propertiesWithAgentsPath(dir));

    List<AgentDefinition> agents = registry.findAll();
    assertEquals(1, agents.size());
    assertEquals("widget", agents.get(0).name());
    assertEquals(List.of("helper"), agents.get(0).delegatesTo());
  }

  @Test
  void failsSafeOnMissingDirectory() {
    AgentRegistry registry =
        new AgentRegistry(new AppProperties(null), propertiesWithAgentsPath(Path.of("does-not-exist")));

    assertTrue(registry.findAll().isEmpty());
  }

  @Test
  void findAllCachesAfterFirstLoad() throws Exception {
    // WP1 Architecture Review Must Fix #6: findAll() must not re-scan/re-parse disk on every call.
    Path dir = Files.createTempDirectory("agents-cache-fixture");
    Files.writeString(
        dir.resolve("widget.agent.md"), "---\nname: widget\ntype: agent\ndescription: test\n---\nbody");

    AgentRegistry registry = new AgentRegistry(new AppProperties(null), propertiesWithAgentsPath(dir));
    assertEquals(1, registry.findAll().size());

    Files.writeString(
        dir.resolve("gadget.agent.md"), "---\nname: gadget\ntype: agent\ndescription: test\n---\nbody");

    assertEquals(1, registry.findAll().size());
  }

  private ClaudeProperties defaultProperties() {
    return new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);
  }

  private ClaudeProperties propertiesWithAgentsPath(Path path) {
    return new ClaudeProperties(
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        new ClaudeProperties.Router(null, path.toString(), null, null, 0),
        null);
  }
}
