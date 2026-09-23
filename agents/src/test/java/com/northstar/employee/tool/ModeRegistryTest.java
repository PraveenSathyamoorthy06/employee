package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.model.ModeDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Phase 2 WP1 Gate 1: {@link ModeRegistry} activation against the real {@code .claude/modes} tree. */
class ModeRegistryTest {

  @Test
  void loadsAllFourRealModes() {
    ModeRegistry registry = new ModeRegistry(new AppProperties(null), defaultProperties());

    Set<String> names =
        registry.findAll().stream().map(ModeDefinition::name).collect(Collectors.toSet());

    assertEquals(Set.of("default-mode", "execution-mode", "plan-mode", "review-mode"), names);
  }

  @Test
  void parsesDefaultsBlockForDefaultMode() {
    ModeRegistry registry = new ModeRegistry(new AppProperties(null), defaultProperties());

    Optional<ModeDefinition> defaultMode = registry.findByName("default-mode");

    assertTrue(defaultMode.isPresent());
    assertEquals("moderate", defaultMode.get().defaults().get("strictness"));
    assertEquals("false", defaultMode.get().defaults().get("auto-propose-tests"));
    assertEquals("false", defaultMode.get().defaults().get("apply-patches"));
  }

  @Test
  void modesWithoutADefaultsBlockHaveEmptyDefaults() {
    ModeRegistry registry = new ModeRegistry(new AppProperties(null), defaultProperties());

    Optional<ModeDefinition> executionMode = registry.findByName("execution-mode");

    assertTrue(executionMode.isPresent());
    assertTrue(executionMode.get().defaults().isEmpty());
  }

  @Test
  void findByNameIsUnknownForNonExistentMode() {
    ModeRegistry registry = new ModeRegistry(new AppProperties(null), defaultProperties());

    assertTrue(registry.findByName("does-not-exist").isEmpty());
  }

  @Test
  void findsAllAgainstFixtureDirectory() throws Exception {
    Path dir = Files.createTempDirectory("modes-fixture");
    Files.writeString(
        dir.resolve("custom-mode.md"), "---\nname: custom-mode\ntype: mode\ndescription: test\n---\nbody");

    ModeRegistry registry = new ModeRegistry(new AppProperties(null), propertiesWithModesPath(dir));

    List<ModeDefinition> modes = registry.findAll();
    assertEquals(1, modes.size());
    assertEquals("custom-mode", modes.get(0).name());
  }

  @Test
  void failsSafeOnMissingDirectory() {
    ModeRegistry registry =
        new ModeRegistry(new AppProperties(null), propertiesWithModesPath(Path.of("does-not-exist")));

    assertTrue(registry.findAll().isEmpty());
  }

  @Test
  void findAllCachesAfterFirstLoad() throws Exception {
    // WP1 Architecture Review Must Fix #6: findAll() must not re-scan/re-parse disk on every call.
    Path dir = Files.createTempDirectory("modes-cache-fixture");
    Files.writeString(
        dir.resolve("custom-mode.md"), "---\nname: custom-mode\ntype: mode\ndescription: test\n---\nbody");

    ModeRegistry registry = new ModeRegistry(new AppProperties(null), propertiesWithModesPath(dir));
    assertEquals(1, registry.findAll().size());

    Files.writeString(
        dir.resolve("other-mode.md"), "---\nname: other-mode\ntype: mode\ndescription: test\n---\nbody");

    assertEquals(1, registry.findAll().size());
  }

  private ClaudeProperties defaultProperties() {
    return new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);
  }

  private ClaudeProperties propertiesWithModesPath(Path path) {
    return new ClaudeProperties(
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        new ClaudeProperties.Router(null, null, path.toString(), null, 0),
        null);
  }
}
