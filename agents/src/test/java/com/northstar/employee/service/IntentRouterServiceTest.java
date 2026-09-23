package com.northstar.employee.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.config.ContextLoader;
import com.northstar.employee.tool.AgentDefinitionSource;
import com.northstar.employee.tool.ModeDefinitionSource;
import com.northstar.employee.tool.RawRoutingOutput;
import com.northstar.employee.tool.RouterResponse;
import com.northstar.employee.tool.RoutingValidator;
import com.northstar.employee.tool.SkillDefinitionSource;
import com.northstar.employee.tool.Tool;
import com.northstar.employee.tool.ToolRegistry;
import com.northstar.employee.tool.ToolResult;
import com.northstar.employee.tool.ToolRouter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Exercises only the deterministic, network-independent fallback path: a blank/unresolvable
 * system prompt path short-circuits {@code classifyRaw} before any Anthropic API call is made
 * (see {@code IntentRouterService.classifyRaw}). The live-LLM path is intentionally not covered
 * here since it requires a real Anthropic API key/network access.
 */
class IntentRouterServiceTest {

  @Test
  void fallsBackToKeywordRouterWhenSystemPromptIsUnresolvable() throws Exception {
    IntentRouterService service = buildService();

    RouterResponse response = service.classify("Who is Alice Smith?");

    assertEquals("fallback", response.source());
    assertEquals("execution", response.mode());
    assertTrue(response.skills().contains("employee-search"));
    assertEquals(response.skills().get(0), response.intent());
  }

  @Test
  void toSkillsListGuardsAgainstNullSkill() {
    assertEquals(List.of(), IntentRouterService.toSkillsList(null));
  }

  @Test
  void toSkillsListWrapsNonNullSkill() {
    assertEquals(List.of("employee-search"), IntentRouterService.toSkillsList("employee-search"));
  }

  /**
   * Exercises the primary (LLM-success) parsing path — {@code parseRaw} is the logic that runs on
   * every successful classifier response, which previously had zero coverage (Sanity Review
   * Finding: happy-path routing has no regression test). The live Anthropic network call itself
   * is intentionally not invoked here, consistent with this file's existing fallback-only test.
   */
  @Test
  void parseRawParsesSuccessfulLlmResponseIntoRawRoutingOutput() throws Exception {
    IntentRouterService service = buildService();

    RawRoutingOutput raw = service.parseRaw(
        "{"
            + "\"intent\":\"lookup-employee\","
            + "\"primaryAgent\":\"claude\","
            + "\"secondaryAgents\":[\"claude\"],"
            + "\"skills\":[\"employee-search\"],"
            + "\"tools\":[\"search_employee\"],"
            + "\"mode\":\"execution\","
            + "\"contexts\":[\"hint\"],"
            + "\"confidence\":0.93,"
            + "\"confidenceBreakdown\":{\"intent\":0.9},"
            + "\"reason\":\"matched schema\""
            + "}");

    assertEquals("lookup-employee", raw.intent());
    assertEquals("claude", raw.primaryAgent());
    assertEquals(List.of("claude"), raw.secondaryAgents());
    assertEquals(List.of("employee-search"), raw.skills());
    assertEquals(List.of("search_employee"), raw.tools());
    assertEquals("execution", raw.mode());
    assertEquals(List.of("hint"), raw.contexts());
    assertEquals(0.93, raw.confidence());
    assertEquals(0.9, raw.confidenceBreakdown().get("intent"));
    assertEquals("matched schema", raw.reason());
    assertEquals("llm", raw.source());
  }

  /** End-to-end happy path: parsed LLM output flows through the real validator into a trusted response. */
  @Test
  void llmSuccessOutputValidatesIntoTrustedRouterResponse() throws Exception {
    RoutingValidator validator = buildValidatorWithKnownEmployeeSearch();
    RawRoutingOutput raw = new RawRoutingOutput(
        "lookup-employee", "", List.of(), List.of("employee-search"), List.of("search_employee"),
        "execution", List.of(), 0.93, Map.of(), "matched schema", "llm");

    RouterResponse response = validator.validate(raw);

    assertEquals("llm", response.source());
    assertEquals("execution", response.mode());
    assertEquals(List.of("employee-search"), response.skills());
    assertEquals(List.of("search_employee"), response.tools());
    assertEquals(0.93, response.confidence());
  }

  private IntentRouterService buildService() throws Exception {
    Path agentsDir = Files.createTempDirectory("agents-dir");
    Path modesDir = Files.createTempDirectory("modes-dir");
    Files.writeString(modesDir.resolve("execution-mode.md"), "content");
    Path skillsDir = Files.createTempDirectory("skills-dir");
    Files.createDirectory(skillsDir.resolve("employee-search"));

    ClaudeProperties.Router router =
        new ClaudeProperties.Router(
            "does-not-exist/prompt.txt", agentsDir.toString(), modesDir.toString(), skillsDir.toString(), 0);
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, router, null);
    AppProperties appProperties = new AppProperties(null);

    ToolRegistry toolRegistry = new ToolRegistry(List.of(new TestTool("search_employee")));
    ToolRouter fallback = new ToolRouter(toolRegistry);
    ContextLoader contextLoader = new ContextLoader(properties, appProperties);
    RoutingValidator validator =
        new RoutingValidator(
            new AgentDefinitionSource(appProperties, properties),
            new ModeDefinitionSource(appProperties, properties),
            new SkillDefinitionSource(appProperties, properties),
            toolRegistry);

    return new IntentRouterService(fallback, properties, contextLoader, validator);
  }

  private RoutingValidator buildValidatorWithKnownEmployeeSearch() throws Exception {
    Path agentsDir = Files.createTempDirectory("agents-dir");
    Path modesDir = Files.createTempDirectory("modes-dir");
    Files.writeString(modesDir.resolve("execution-mode.md"), "content");
    Path skillsDir = Files.createTempDirectory("skills-dir");
    Files.createDirectory(skillsDir.resolve("employee-search"));

    ClaudeProperties.Router router =
        new ClaudeProperties.Router(null, agentsDir.toString(), modesDir.toString(), skillsDir.toString(), 0);
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, router, null);
    AppProperties appProperties = new AppProperties(null);
    ToolRegistry toolRegistry = new ToolRegistry(List.of(new TestTool("search_employee")));

    return new RoutingValidator(
        new AgentDefinitionSource(appProperties, properties),
        new ModeDefinitionSource(appProperties, properties),
        new SkillDefinitionSource(appProperties, properties),
        toolRegistry);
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
