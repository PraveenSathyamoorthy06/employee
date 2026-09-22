package com.northstar.employee.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.tool.ToolRouter;
import com.northstar.employee.tool.RouterResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RouterService {
  private static final Logger log = LoggerFactory.getLogger(RouterService.class);

  private final ToolRouter fallback;
  private final AnthropicClient client;
  private final ObjectMapper mapper = new ObjectMapper();
  private final String model;

  public RouterService(ToolRouter fallback, ClaudeProperties claudeProperties) {
    this.fallback = fallback;
    this.client = AnthropicOkHttpClient.fromEnv();
    this.model = claudeProperties.routerModel();

    String envModel = System.getenv("CLAUDE_MODEL");
    if (envModel != null && !envModel.isBlank()) {
      log.warn(
          "CLAUDE_MODEL env var is deprecated as of Phase 0 and will stop being read in a "
              + "future release; it is still honored today via ClaudeProperties.routerModel(). "
              + "Set claude.router-model in application.yml instead.");
    }
  }

  /**
   * Classify the prompt using a small LLM classifier. Returns parsed JSON RouterResponse on success;
   * otherwise falls back to the keyword-based ToolRouter.
   */
  public com.northstar.employee.tool.RouterResponse classify(String prompt) {
    try {
      String system = "You are a lightweight router. Given a user's prompt, return a JSON object with fields: intent, mode, skills (array of skill names), tools (array of tool names), confidence (0.0-1.0), reason. Only return valid JSON and nothing else.";

      List<MessageParam> messages = new ArrayList<>();
      messages.add(MessageParam.builder().role(MessageParam.Role.SYSTEM).content(system).build());
      messages.add(MessageParam.builder().role(MessageParam.Role.USER).content(prompt).build());

      MessageCreateParams.Builder builder = MessageCreateParams.builder()
          .model(model)
          .messages(messages)
          .maxTokens(256);

      Message response = client.messages().create(builder.build());

      StringBuilder text = new StringBuilder();
      response.content().forEach(block -> block.text().ifPresent(t -> text.append(t.text())));
      String body = text.toString().trim();
      if (body.isEmpty()) {
        log.debug("Router LLM returned empty response, falling back to keyword router");
        return fromFallback(prompt);
      }

      // Try to parse JSON from the model output
      JsonNode node = mapper.readTree(body);
      String intent = node.has("intent") ? node.get("intent").asText() : "unknown";
      String mode = node.has("mode") ? node.get("mode").asText() : "execution";
      List<String> skills = new ArrayList<>();
      if (node.has("skills") && node.get("skills").isArray()) {
        node.get("skills").forEach(n -> skills.add(n.asText()));
      }
      List<String> tools = new ArrayList<>();
      if (node.has("tools") && node.get("tools").isArray()) {
        node.get("tools").forEach(n -> tools.add(n.asText()));
      }
      double confidence = node.has("confidence") ? node.get("confidence").asDouble(0.0) : 0.0;
      String reason = node.has("reason") ? node.get("reason").asText() : "llm-classifier";

      com.northstar.employee.tool.RouterResponse rr = new com.northstar.employee.tool.RouterResponse(intent, mode, skills, tools, confidence, reason);
      log.info("Router LLM classified prompt: intent={}, mode={}, skills={}, tools={}, confidence={}", rr.intent(), rr.mode(), rr.skills(), rr.tools(), rr.confidence());
      return rr;
    } catch (Exception e) {
      log.warn("LLM router failed: {}. Falling back to keyword router.", e.getMessage());
      return fromFallback(prompt);
    }
  }

  private com.northstar.employee.tool.RouterResponse fromFallback(String prompt) {
    var decision = fallback.classify(prompt);
    List<String> tools = new ArrayList<>();
    decision.tools().forEach(t -> tools.add(t.getName()));
    List<String> skills = new ArrayList<>();
    skills.add(decision.skill());
    return new com.northstar.employee.tool.RouterResponse(decision.skill(), decision.mode(), skills, tools, decision.confidence(), "fallback-keyword");
  }
}
