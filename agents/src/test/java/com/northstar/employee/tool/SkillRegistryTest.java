package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.model.SkillDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Phase 2 WP1 Gate 1 / Acceptance Criterion #3: {@link SkillRegistry#findAll()} must return
 * exactly the Northstar HR business skills and must never return any of the architecture-discovery
 * meta-skills that also live under {@code .claude/skills/}.
 */
class SkillRegistryTest {

  private static final Set<String> EXPECTED_BUSINESS_SKILLS =
      Set.of("employee-search", "org-comparison", "manager-insights", "workforce-analytics");

  /** The full set of architecture-discovery meta-skill directory names under {@code .claude/skills/}. */
  private static final Set<String> META_DISCOVERY_SKILLS =
      Set.of(
          "architecture-discover", "architecture-review", "claude", "code-review", "config",
          "governance", "prompt", "routing", "runtime", "security", "skill", "synthesiser", "tool");

  @Test
  void findAllReturnsExactlyTheBusinessSkillAllowlist() {
    SkillRegistry registry = new SkillRegistry(new AppProperties(null), defaultProperties());

    Set<String> names =
        registry.findAll().stream().map(SkillDefinition::name).collect(Collectors.toSet());

    assertEquals(EXPECTED_BUSINESS_SKILLS, names);
  }

  @Test
  void findAllNeverReturnsAnyMetaDiscoverySkill() {
    SkillRegistry registry = new SkillRegistry(new AppProperties(null), defaultProperties());

    Set<String> names =
        registry.findAll().stream().map(SkillDefinition::name).collect(Collectors.toSet());

    for (String metaSkill : META_DISCOVERY_SKILLS) {
      assertFalse(names.contains(metaSkill), "SkillRegistry.findAll() must exclude meta-skill: " + metaSkill);
      assertTrue(registry.findByName(metaSkill).isEmpty(), "findByName must exclude meta-skill: " + metaSkill);
    }
  }

  @Test
  void governanceMetaSkillExistsOnDiskButIsExcludedFromFindAll() {
    // WP1 Architecture Review Should Fix #9: prove the negative case is meaningful, not vacuous —
    // .claude/skills/governance/SKILL.md really exists on disk and is still filtered out. Resolved
    // the same way AppProperties/ClaudeProperties.Router resolve it in production (relative to
    // the JVM working directory).
    Path governanceSkillFile =
        Path.of(System.getProperty("user.dir", "."), "..", ".claude", "skills", "governance", "SKILL.md")
            .normalize();
    assertTrue(
        Files.isRegularFile(governanceSkillFile),
        "expected " + governanceSkillFile.toAbsolutePath() + " to exist on disk");

    SkillRegistry registry = new SkillRegistry(new AppProperties(null), defaultProperties());

    assertTrue(registry.findByName("governance").isEmpty());
    assertFalse(
        registry.findAll().stream().map(SkillDefinition::name).anyMatch("governance"::equals));
  }

  @Test
  void findByNameResolvesAllowlistedBusinessSkill() {
    SkillRegistry registry = new SkillRegistry(new AppProperties(null), defaultProperties());

    assertTrue(registry.findByName("employee-search").isPresent());
  }

  @Test
  void allowlistFilterAppliesEvenWhenMetaSkillsHaveWellFormedFrontMatter() throws Exception {
    Path dir = Files.createTempDirectory("skills-fixture");
    writeSkill(dir, "employee-search", "Search for employees");
    writeSkill(dir, "architecture", "Meta discovery skill");

    ClaudeProperties properties = propertiesWithSkillsPath(dir, List.of("employee-search"));
    SkillRegistry registry = new SkillRegistry(new AppProperties(null), properties);

    List<SkillDefinition> skills = registry.findAll();
    assertEquals(1, skills.size());
    assertEquals("employee-search", skills.get(0).name());
  }

  @Test
  void failsSafeOnMissingDirectory() {
    SkillRegistry registry =
        new SkillRegistry(new AppProperties(null), propertiesWithSkillsPath(Path.of("does-not-exist"), null));

    assertTrue(registry.findAll().isEmpty());
  }

  @Test
  void findAllCachesAfterFirstLoad() throws Exception {
    // WP1 Architecture Review Must Fix #6: findAll() must not re-scan/re-parse disk on every call.
    Path dir = Files.createTempDirectory("skills-cache-fixture");
    writeSkill(dir, "employee-search", "Search for employees");

    ClaudeProperties properties = propertiesWithSkillsPath(dir, List.of("employee-search", "manager-insights"));
    SkillRegistry registry = new SkillRegistry(new AppProperties(null), properties);
    assertEquals(1, registry.findAll().size());

    writeSkill(dir, "manager-insights", "Manager insights");

    assertEquals(1, registry.findAll().size());
  }

  private static void writeSkill(Path root, String name, String description) throws Exception {
    Path skillDir = root.resolve(name);
    Files.createDirectories(skillDir);
    Files.writeString(
        skillDir.resolve("SKILL.md"),
        "---\nname: " + name + "\ntype: skill\ndescription: " + description + "\ncontext: [hr]\n---\nbody");
  }

  private ClaudeProperties defaultProperties() {
    return new ClaudeProperties(null, null, null, null, null, null, null, null, null, null);
  }

  private ClaudeProperties propertiesWithSkillsPath(Path path, List<String> allowlist) {
    return new ClaudeProperties(
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        new ClaudeProperties.Router(null, null, null, path.toString(), 0),
        new ClaudeProperties.Skills(allowlist));
  }
}
