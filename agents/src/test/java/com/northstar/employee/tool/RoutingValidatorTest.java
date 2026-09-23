package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RoutingValidatorTest {

  private RoutingValidator validator;

  @BeforeEach
  void setUp() throws Exception {
    Path agentsDir = Files.createTempDirectory("agents-dir");
    Files.writeString(agentsDir.resolve("claude.agent.md"), "content");

    Path modesDir = Files.createTempDirectory("modes-dir");
    Files.writeString(modesDir.resolve("execution-mode.md"), "content");
    Files.writeString(modesDir.resolve("review-mode.md"), "content");

    Path skillsDir = Files.createTempDirectory("skills-dir");
    Files.createDirectory(skillsDir.resolve("employee-search"));

    ClaudeProperties.Router router =
        new ClaudeProperties.Router(
            null, agentsDir.toString(), modesDir.toString(), skillsDir.toString(), 0);
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, router, null);
    AppProperties appProperties = new AppProperties(null);

    ToolRegistry toolRegistry = new ToolRegistry(List.of(new TestTool("search_employee")));

    validator =
        new RoutingValidator(
            new AgentDefinitionSource(appProperties, properties),
            new ModeDefinitionSource(appProperties, properties),
            new SkillDefinitionSource(appProperties, properties),
            toolRegistry);
  }

  @Test
  void keepsKnownNamesAndDropsUnknownOnes() {
    RawRoutingOutput raw =
        new RawRoutingOutput(
            "intent",
            "claude",
            List.of("claude", "ghost-agent"),
            List.of("employee-search", "reporting"),
            List.of("search_employee", "get_open_position"),
            "execution",
            List.of(),
            0.9,
            Map.of(),
            "reason",
            "llm");

    RouterResponse response = validator.validate(raw);

    assertEquals("claude", response.primaryAgent());
    assertEquals(List.of("claude"), response.secondaryAgents());
    assertEquals(List.of("employee-search"), response.skills());
    assertEquals(List.of("search_employee"), response.tools());
  }

  @Test
  void unknownPrimaryAgentIsDropped() {
    RawRoutingOutput raw =
        new RawRoutingOutput(
            "intent", "ghost-agent", List.of(), List.of(), List.of(), "execution", List.of(),
            0.9, Map.of(), "reason", "llm");

    RouterResponse response = validator.validate(raw);

    assertEquals("", response.primaryAgent());
  }

  @Test
  void bareModeNameMatchesModeFileWithSuffix() {
    RawRoutingOutput raw =
        new RawRoutingOutput(
            "intent", "", List.of(), List.of(), List.of(), "review", List.of(),
            0.9, Map.of(), "reason", "llm");

    RouterResponse response = validator.validate(raw);

    assertEquals("review", response.mode());
  }

  @Test
  void unknownModeFallsBackToExecutionDefault() {
    RawRoutingOutput raw =
        new RawRoutingOutput(
            "intent", "", List.of(), List.of(), List.of(), "not-a-real-mode", List.of(),
            0.9, Map.of(), "reason", "llm");

    RouterResponse response = validator.validate(raw);

    assertEquals("execution", response.mode());
  }

  @Test
  void nullModeFallsBackToExecutionDefault() {
    RawRoutingOutput raw =
        new RawRoutingOutput(
            "intent", "", List.of(), List.of(), List.of(), null, List.of(),
            0.9, Map.of(), "reason", "llm");

    RouterResponse response = validator.validate(raw);

    assertEquals("execution", response.mode());
  }

  @Test
  void contextsAndConfidenceBreakdownPassThroughUnvalidated() {
    RawRoutingOutput raw =
        new RawRoutingOutput(
            "intent", "", List.of(), List.of(), List.of(), "execution",
            List.of("free-form-hint"), 0.9, Map.of("dimension", 1.5), "reason", "llm");

    RouterResponse response = validator.validate(raw);

    assertTrue(response.contexts().contains("free-form-hint"));
    assertEquals(1.0, response.confidenceBreakdown().get("dimension"));
  }

  private static final class TestTool implements Tool {
    private final String name;

    private TestTool(String name) {
      this.name = name;
    }

    @Override
    public String getName() {
      return name;
    }

    @Override
    public String getDescription() {
      return "test tool";
    }

    @Override
    public Map<String, Object> getInputSchema() {
      return Map.of();
    }

    @Override
    public List<String> getRequiredParameters() {
      return List.of();
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
      return ToolResult.success("ok");
    }
  }
}
