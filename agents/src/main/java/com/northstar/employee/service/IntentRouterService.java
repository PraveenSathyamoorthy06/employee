package com.northstar.employee.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.config.ContextLoader;
import com.northstar.employee.tool.RawRoutingOutput;
import com.northstar.employee.tool.RouterResponse;
import com.northstar.employee.tool.RoutingValidator;
import com.northstar.employee.tool.ToolRouter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Formalized replacement for the original {@code RouterService}. Behavior is unchanged: an LLM
 * classifier is tried first, falling back to the keyword-based {@link ToolRouter} on any
 * failure, empty response, or parse error. Phase 1 additions: the system prompt is externalized
 * to {@code .claude/prompts/intent-router-system.txt} (via {@code claude.router.prompt-path}),
 * the raw model/fallback output is captured as an unvalidated {@link RawRoutingOutput} and passed
 * through {@link RoutingValidator} before being returned, and the response schema is extended
 * with {@code primaryAgent}, {@code secondaryAgents}, {@code contexts}, {@code
 * confidenceBreakdown}, {@code schemaVersion}, and {@code source}.
 */
@Component
public class IntentRouterService {
  private static final Logger log = LoggerFactory.getLogger(IntentRouterService.class);

  private final ToolRouter fallback;
  private final AnthropicClient client;
  private final ContextLoader contextLoader;
  private final ClaudeProperties claudeProperties;
  private final RoutingValidator validator;
  private final ObjectMapper mapper = new ObjectMapper();
  private final String model;

  public IntentRouterService(
      ToolRouter fallback,
      ClaudeProperties claudeProperties,
      ContextLoader contextLoader,
      RoutingValidator validator) {
    this.fallback = fallback;
    this.client = AnthropicOkHttpClient.fromEnv();
    this.model = claudeProperties.routerModel();
    this.contextLoader = contextLoader;
    this.claudeProperties = claudeProperties;
    this.validator = validator;

    String envModel = System.getenv("CLAUDE_MODEL");
    if (envModel != null && !envModel.isBlank()) {
      log.warn(
          "CLAUDE_MODEL env var is deprecated as of Phase 0 and will stop being read in a "
              + "future release; it is still honored today via ClaudeProperties.routerModel(). "
              + "Set claude.router-model in application.yml instead.");
    }
  }

  /**
   * Classify the prompt using a small LLM classifier. Returns a validated {@link RouterResponse}
   * on success; otherwise falls back to the keyword-based {@link ToolRouter}.
   */
  public RouterResponse classify(String prompt) {
    RawRoutingOutput raw = classifyRaw(prompt);
    return validator.validate(raw);
  }

  private RawRoutingOutput classifyRaw(String prompt) {
    try {
      String system = contextLoader.load(claudeProperties.router().promptPath());
      if (system == null || system.isBlank()) {
        log.warn(
            "Intent router system prompt at '{}' was empty; falling back to keyword router",
            claudeProperties.router().promptPath());
        return fromFallback(prompt);
      }

      List<MessageParam> messages = new ArrayList<>();
      messages.add(MessageParam.builder().role(MessageParam.Role.USER).content(prompt).build());

      MessageCreateParams.Builder builder =
          MessageCreateParams.builder().model(model).messages(messages).system(system).maxTokens(256);

      Message response = client.messages().create(builder.build());

      StringBuilder text = new StringBuilder();
      response.content().forEach(block -> block.text().ifPresent(t -> text.append(t.text())));
      String body = text.toString().trim();
      if (body.isEmpty()) {
        log.debug("Router LLM returned empty response, falling back to keyword router");
        return fromFallback(prompt);
      }

      RawRoutingOutput raw = parseRaw(body);
      log.info(
          "Router LLM classified prompt: intent={}, primaryAgent={}, mode={}, skills={}, tools={}, confidence={}",
          raw.intent(), raw.primaryAgent(), raw.mode(), raw.skills(), raw.tools(), raw.confidence());
      return raw;
    } catch (Exception e) {
      log.warn("LLM router failed: {}. Falling back to keyword router.", e.getMessage());
      return fromFallback(prompt);
    }
  }

  RawRoutingOutput parseRaw(String body) throws com.fasterxml.jackson.core.JsonProcessingException {
    JsonNode node = mapper.readTree(body);
    String intent = node.has("intent") ? node.get("intent").asText() : "unknown";
    String primaryAgent = node.has("primaryAgent") ? node.get("primaryAgent").asText() : "";
    List<String> secondaryAgents = readStringArray(node, "secondaryAgents");
    List<String> skills = readStringArray(node, "skills");
    List<String> tools = readStringArray(node, "tools");
    String mode = node.has("mode") ? node.get("mode").asText() : "execution";
    List<String> contexts = readStringArray(node, "contexts");
    double confidence = node.has("confidence") ? node.get("confidence").asDouble(0.0) : 0.0;
    Map<String, Double> confidenceBreakdown = readNumberMap(node, "confidenceBreakdown");
    String reason = node.has("reason") ? node.get("reason").asText() : "llm-classifier";

    return new RawRoutingOutput(
        intent, primaryAgent, secondaryAgents, skills, tools, mode, contexts, confidence,
        confidenceBreakdown, reason, "llm");
  }

  private List<String> readStringArray(JsonNode node, String field) {
    List<String> values = new ArrayList<>();
    if (node.has(field) && node.get(field).isArray()) {
      node.get(field).forEach(n -> values.add(n.asText()));
    }
    return values;
  }

  private Map<String, Double> readNumberMap(JsonNode node, String field) {
    Map<String, Double> values = new LinkedHashMap<>();
    if (node.has(field) && node.get(field).isObject()) {
      node.get(field).fields().forEachRemaining(entry -> values.put(entry.getKey(), entry.getValue().asDouble(0.0)));
    }
    return values;
  }

  /**
   * Adapts {@link ToolRouter}'s {@link RouterResponse} (WP2: {@code ToolRouter.classify()} now
   * returns the same canonical type as the LLM path, retiring the singular-skill {@code
   * RoutingDecision} shape) into the {@link RawRoutingOutput} shape this class's LLM path also
   * produces, so both feed {@link RoutingValidator} identically. Preserves the existing quirk
   * (Sanity Review Finding F1) where the fallback's single skill name is reused as both {@code
   * intent} and the sole entry of {@code skills}.
   */
  private RawRoutingOutput fromFallback(String prompt) {
    RouterResponse response = fallback.classify(prompt);

    return new RawRoutingOutput(
        response.intent(),
        "",
        List.of(),
        response.skills(),
        response.tools(),
        response.mode(),
        List.of(),
        response.confidence(),
        Map.of(),
        "fallback-keyword",
        "fallback");
  }

  /**
   * Explicit null-guard for wrapping a single skill name into a list (Sanity Review Finding F1).
   * No longer called by {@link #fromFallback(String)} as of WP2 ({@code ToolRouter} builds this
   * list itself now) — retained as a tested utility.
   */
  static List<String> toSkillsList(String skill) {
    return skill == null ? List.of() : List.of(skill);
  }
}
