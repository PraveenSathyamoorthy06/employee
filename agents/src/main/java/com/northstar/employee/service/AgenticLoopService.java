package com.northstar.employee.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonObject;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.TextBlockParam;
import com.anthropic.models.messages.ToolResultBlockParam;
import com.anthropic.models.messages.ToolUseBlockParam;
import com.anthropic.models.messages.Usage;
import com.northstar.employee.model.AgentReplyResponse;
import com.northstar.employee.model.AgentStreamEvent;
import com.northstar.employee.enums.StopReason;
import com.northstar.employee.tool.ToolRegistry;
import com.northstar.employee.config.ContextBuilder;
import com.northstar.employee.config.ContextLoader;
import com.northstar.employee.tool.ConfidencePolicy;
import com.northstar.employee.tool.ToolResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;
import reactor.core.scheduler.Schedulers;

/**
 * Runs the Claude agentic loop: sends the prompt, executes any tools Claude requests
 * via {@link ToolRegistry}, feeds the results back, and repeats until Claude produces
 * a final text response.
 */
@Service
public class AgenticLoopService {

  private static final Logger log = LoggerFactory.getLogger(AgenticLoopService.class);

  private static final int MAX_ITERATIONS = 5;
  private static final long MAX_TOKENS = 1024L;

  private final AnthropicClient client;
  private final ToolRegistry toolRegistry;
  private final ContextLoader contextLoader;
  private final ContextBuilder contextBuilder;
  private final IntentRouterService intentRouterService;
  private final ConfidencePolicy confidencePolicy;
  private final MemorySummarizer memorySummarizer;
  private final String model;
  private final List<String> allowedModels;
  private long workflowInputTokens = 0L;
  private long workflowOutputTokens = 0L;
  private long workflowThinkingTokens = 0L;

  public AgenticLoopService(
      ToolRegistry toolRegistry,
      ContextLoader contextLoader,
      ContextBuilder contextBuilder,
      IntentRouterService intentRouterService,
      ConfidencePolicy confidencePolicy,
      MemorySummarizer memorySummarizer,
      @Value("${claude.model}") String model,
      @Value("${claude.models}") String modelsCsv) {
    this.client = AnthropicOkHttpClient.fromEnv();
    this.toolRegistry = toolRegistry;
    this.contextLoader = contextLoader;
    this.contextBuilder = contextBuilder;
    this.intentRouterService = intentRouterService;
    this.confidencePolicy = confidencePolicy;
    this.memorySummarizer = memorySummarizer;
    this.model = model;
    this.allowedModels = Arrays.stream(modelsCsv.split(","))
        .map(String::trim)
        .filter(value -> !value.isBlank())
        .toList();
  }
  
  public List<ContentBlock> decomposeTopics(String prompt) {
	  
	  List<MessageParam> messages = new ArrayList<>();
	  messages.add(MessageParam.builder()
			  .role(MessageParam.Role.USER)
			  .content(prompt)
			  .build());
	  MessageCreateParams.Builder msgParam = MessageCreateParams.builder()
			  .model(model)
			  .messages(messages)
			  .maxTokens(MAX_TOKENS);
	  toolRegistry.toApiTools().forEach(msgParam::addTool);
	  
	  Message response = client.messages().create(msgParam.build());
	  
	  return response.content();
  }
  
  public AgentReplyResponse orchestrateAgents(String prompt) {
	  
	  Map<String, Object> coordinator = new HashMap<String, Object>();
	  
	  coordinator.put("systemPrompt", prompt);
	  coordinator.put("subAgents", toolRegistry.toApiTools());
	  
	  List<ContentBlock> subTopics = decomposeTopics(prompt);
	  
	  return new AgentReplyResponse(prompt, prompt, false);
  }

  public AgentReplyResponse generateReply(String prompt, String selectedDepartment) {
    String correlationId = UUID.randomUUID().toString();
    log.info("Starting agentic loop for department='{}', correlationId={}", selectedDepartment, correlationId);
    log.debug("Prompt for agentic loop: {}", prompt);

    com.northstar.employee.tool.RouterResponse routerResponse = intentRouterService.classify(prompt);
    String selectedSkill = routerResponse.skills().isEmpty() ? "employee-search" : routerResponse.skills().get(0);
    String selectedMode = routerResponse.mode();
    String systemContext = contextBuilder.buildContext(prompt, selectedSkill, selectedMode, correlationId);
    long estimatedTokens = contextBuilder.estimateTokenCount(systemContext);
    if (contextBuilder.exceedsSafeLimit(systemContext)) {
      log.warn(
          "Context size exceeded safe limits before Anthropic call: rulesVersion={}, selectedSkill={}, selectedMode={}, contextLength={}, estimatedTokens={}, maxChars={}, maxTokens={}, correlationId={}",
          contextBuilder.getRulesVersion(),
          "employee-search",
          "execution",
          systemContext.length(),
          estimatedTokens,
          12000L,
          2800L,
          correlationId);
      return new AgentReplyResponse(
          "The request context is too large to process safely. Please shorten the prompt or split the request.",
          selectedDepartment,
          false);
    }
    log.info(
      "Anthropic request audit: rulesVersion={}, selectedSkill={}, selectedMode={}, routerConfidence={}, selectedTools={}, loadedLocations={}, contextLength={}, estimatedTokens={}, contextFingerprint={}, correlationId={}",
      contextBuilder.getRulesVersion(),
      selectedSkill,
      selectedMode,
      routerResponse.confidence(),
      routerResponse.tools(),
      contextBuilder.getLoadedLocations(),
      systemContext.length(),
      estimatedTokens,
      hashContext(systemContext),
      correlationId);

    long requestInputTokens = 0L;
    long requestOutputTokens = 0L;
    long requestThinkingTokens = 0L;

    List<MessageParam> messages = new ArrayList<>();

    String trimmedPrompt = memorySummarizer.summarize(prompt);
    if (trimmedPrompt.length() < prompt.length()) {
      messages.add(initialUserMessage(trimmedPrompt, selectedDepartment));
    } else {
      messages.add(initialUserMessage(prompt, selectedDepartment));
    }

    try {
      for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
        log.debug("Agentic loop iteration {}/{}", iteration + 1, MAX_ITERATIONS);

        MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
            .model(model)
            .maxTokens(MAX_TOKENS)
            .messages(messages)
            .system(systemContext);

//        MessageCreateParams.System.class.getMethods();
        // Choose tools based on router response; fallback to all tools when confidence is low
        if (confidencePolicy.shouldNarrowTools(routerResponse)) {
          toolRegistry.toApiTools(routerResponse.tools()).forEach(paramsBuilder::addTool);
        } else {
          toolRegistry.toApiTools().forEach(paramsBuilder::addTool);
        }

        Message response = client.messages().create(paramsBuilder.build());
        Usage usage = response.usage();

        long inputTokens = (long) usage.inputTokens();
        long outputTokens = (long) usage.outputTokens();

        long thinkingTokens = 0L;
        try {
          Map<String, JsonValue> additionalProps = usage._additionalProperties();
          if (additionalProps != null) {
            Object od = additionalProps.get("output_tokens_details");
            if (od instanceof JsonObject) {
              JsonObject outputDetails = (JsonObject) od;
              JsonValue opThinking = null;
              try {
                opThinking = outputDetails.values().get("thinking_tokens");
              } catch (Exception ignored) {
              }
              if (opThinking != null && opThinking.asNumber().isPresent()) {
                Number n = (Number) opThinking.asNumber().get();
                thinkingTokens = n.longValue();
              }
            }
          }
        } catch (Exception e) {
          log.debug("Unable to parse thinking tokens", e);
        }

        StopReason stopReason = StopReason.fromApiValue(String.valueOf(response.stopReason().map(Object::toString).orElse("")));
        log.debug("Iteration {} ipToken: {} opToken: {} thinkingToken: {} stop reason: {}", iteration + 1, inputTokens, outputTokens, thinkingTokens, stopReason);
        
        requestInputTokens += inputTokens;
        requestOutputTokens += outputTokens;
        requestThinkingTokens += thinkingTokens;
        
        if (stopReason != StopReason.UNKNOWN) {
          if (stopReason == StopReason.END_TURN || stopReason == StopReason.MAX_TOKENS) {
            workflowInputTokens += requestInputTokens;
            workflowOutputTokens += requestOutputTokens;
            workflowThinkingTokens += requestThinkingTokens;
            log.info("Agentic loop finished after {} iteration(s) with stop reason {} overall tokens used ip: {} op: {} thinking: {}",
                iteration + 1, stopReason, requestInputTokens, requestOutputTokens, requestThinkingTokens);
            return new AgentReplyResponse(stopReason == StopReason.MAX_TOKENS ? "Max token used for the current prompt, try reducing or splitting the prompt" : extractText(response), selectedDepartment, true);
          } else if (stopReason == StopReason.TOOL_USE) {
            messages.add(toAssistantParam(response));
            messages.add(toToolResultParam(response));
            if (requestInputTokens + requestOutputTokens > 1500L) {
              String summarized = memorySummarizer.summarize(messages.stream()
                  .map(MessageParam::content)
                  .map(Object::toString)
                  .collect(Collectors.joining("\n")));
              messages.clear();
              messages.add(MessageParam.builder()
                  .role(MessageParam.Role.ASSISTANT)
                  .content("Conversation summary: " + summarized)
                  .build());
            }
          }
        } else {
          throw new Exception("Stop Reason is unknown");
        }
      }

      log.warn("Agentic loop exceeded {} iterations without a final answer for department='{}'",
          MAX_ITERATIONS, selectedDepartment);
      return new AgentReplyResponse(
          "The assistant took too many steps to answer that. Please rephrase your question.",
          selectedDepartment,
          false);
    } catch (Exception e) {
      log.error("Agentic loop failed for department='{}'", selectedDepartment, e);
      return new AgentReplyResponse(
          "Unable to reach the assistant right now: " + e.getMessage(),
          selectedDepartment,
          false);
    }
  }

  /**
   * Same agentic loop as {@link #generateReply}, but emits an {@link AgentStreamEvent} for
   * every intermediate step (tool calls, tool results, assistant text) as it happens, instead
   * of only returning the final answer. Bridges the Anthropic SDK's blocking client onto a
   * {@link Flux} via {@code Flux.create} running on a bounded-elastic scheduler, since the SDK
   * has no reactive client to subscribe to directly.
   *
   * <p>Backpressure is honored at the protocol level ({@code BUFFER} overflow strategy plus
   * RSocket's own {@code requestN} flow control on the returned stream), but each event still
   * corresponds to a multi-second blocking Claude API call, so throttling emission has little
   * effect on load — the benefit here is protocol correctness and giving the client explicit
   * control over consumption pace.
   */
  public Flux<AgentStreamEvent> generateReplyStream(
      String prompt, String selectedDepartment, String requestedModel) {
    String correlationId = UUID.randomUUID().toString();
    return Flux.<AgentStreamEvent>create(sink -> {
      String resolvedModel;
      try {
        resolvedModel = resolveModel(requestedModel);
      } catch (IllegalArgumentException e) {
        log.warn("Streaming agentic loop rejected for department='{}': {}", selectedDepartment, e.getMessage());
        sink.next(AgentStreamEvent.error(0, e.getMessage(), selectedDepartment));
        sink.complete();
        return;
      }

      log.info("Starting streaming agentic loop for department='{}', model='{}', correlationId={}",
          selectedDepartment, resolvedModel, correlationId);
      log.debug("Prompt for streaming agentic loop: {}", prompt);

      List<MessageParam> messages = new ArrayList<>();
      com.northstar.employee.tool.RouterResponse routerResponse = intentRouterService.classify(prompt);
      String selectedSkill = routerResponse.skills().isEmpty() ? "employee-search" : routerResponse.skills().get(0);
      String selectedMode = routerResponse.mode();
      String systemContext = contextBuilder.buildContext(prompt, selectedSkill, selectedMode, correlationId);
      long estimatedTokens = contextBuilder.estimateTokenCount(systemContext);
      if (contextBuilder.exceedsSafeLimit(systemContext)) {
        log.warn(
            "Streaming context size exceeded safe limits before Anthropic call: rulesVersion={}, selectedSkill={}, selectedMode={}, contextLength={}, estimatedTokens={}, maxChars={}, maxTokens={}, correlationId={}",
            contextBuilder.getRulesVersion(),
            "employee-search",
            "execution",
            systemContext.length(),
            estimatedTokens,
            12000L,
            2800L,
            correlationId);
        sink.next(AgentStreamEvent.error(
            0,
            "The request context is too large to process safely. Please shorten the prompt or split the request.",
            selectedDepartment));
        sink.complete();
        return;
      }
      log.info(
          "Streaming request audit: rulesVersion={}, selectedSkill={}, selectedMode={}, loadedLocations={}, contextLength={}, estimatedTokens={}, contextFingerprint={}, correlationId={}",
          contextBuilder.getRulesVersion(),
          "employee-search",
          "execution",
          contextBuilder.getLoadedLocations(),
          systemContext.length(),
          estimatedTokens,
          hashContext(systemContext),
          correlationId);
      messages.add(initialUserMessage(prompt, selectedDepartment));

      try {
        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
          log.debug("Streaming agentic loop iteration {}/{}", iteration + 1, MAX_ITERATIONS);

          MessageCreateParams.Builder paramsBuilder = MessageCreateParams.builder()
              .model(resolvedModel)
              .maxTokens(MAX_TOKENS)
              .messages(messages)
              .system(systemContext);

          if (confidencePolicy.shouldNarrowTools(routerResponse)) {
            toolRegistry.toApiTools(routerResponse.tools()).forEach(paramsBuilder::addTool);
          } else {
            toolRegistry.toApiTools().forEach(paramsBuilder::addTool);
          }

          Message response = client.messages().create(paramsBuilder.build());
          StopReason stopReason = StopReason.fromApiValue(
              response.stopReason().map(Object::toString).orElse(""));
          log.debug("Streaming iteration {} stop reason: {}", iteration + 1, stopReason);

          String assistantText = extractPlainText(response);
          if (!assistantText.isBlank()) {
            sink.next(AgentStreamEvent.assistantText(iteration + 1, assistantText, selectedDepartment));
          }

          if (stopReason == StopReason.END_TURN) {
            log.info("Streaming agentic loop finished after {} iteration(s)", iteration + 1);
            sink.next(AgentStreamEvent.endTurn(iteration + 1, extractText(response), selectedDepartment));
            sink.complete();
            return;
          }

          if (stopReason == StopReason.TOOL_USE) {
            messages.add(toAssistantParam(response));
            messages.add(toToolResultParamStreaming(response, iteration + 1, selectedDepartment, sink));
            continue;
          }

          log.debug("Streaming stop reason {} not explicitly handled; continuing loop", stopReason);
        }

        log.warn("Streaming agentic loop exceeded {} iterations without a final answer for department='{}'",
            MAX_ITERATIONS, selectedDepartment);
        sink.next(AgentStreamEvent.error(
            MAX_ITERATIONS,
            "The assistant took too many steps to answer that. Please rephrase your question.",
            selectedDepartment));
        sink.complete();
      } catch (Exception e) {
        log.error("Streaming agentic loop failed for department='{}'", selectedDepartment, e);
        sink.next(AgentStreamEvent.error(
            0, "Unable to reach the assistant right now: " + e.getMessage(), selectedDepartment));
        sink.complete();
      }
    }, FluxSink.OverflowStrategy.BUFFER).subscribeOn(Schedulers.boundedElastic());
  }

  private String resolveModel(String requestedModel) {
    if (requestedModel == null || requestedModel.isBlank()) {
      return model;
    }
    if (!allowedModels.contains(requestedModel)) {
      log.warn("Rejected unsupported model '{}'; allowed models: {}", requestedModel, allowedModels);
      throw new IllegalArgumentException("Unsupported model: " + requestedModel);
    }
    return requestedModel;
  }

  private String hashContext(String context) {
    if (context == null || context.isBlank()) {
      return "empty";
    }
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(context.getBytes(StandardCharsets.UTF_8));
      StringBuilder builder = new StringBuilder(hash.length * 2);
      for (byte current : hash) {
        builder.append(String.format("%02x", current));
      }
      return builder.toString();
    } catch (Exception e) {
      log.warn("Unable to compute context fingerprint", e);
      return "unavailable";
    }
  }

  private MessageParam initialUserMessage(String prompt, String selectedDepartment) {
    return MessageParam.builder()
        .role(MessageParam.Role.USER)
        .content("Selected department: " + selectedDepartment + "\n\n" + prompt)
        .build();
  }

  private MessageParam toAssistantParam(Message response) {
    List<ContentBlockParam> blocks = new ArrayList<>();
    for (var block : response.content()) {
      block.text().ifPresent(text ->
          blocks.add(ContentBlockParam.ofText(TextBlockParam.builder().text(text.text()).build())));
      block.toolUse().ifPresent(toolUse ->
          blocks.add(ContentBlockParam.ofToolUse(ToolUseBlockParam.builder()
              .id(toolUse.id())
              .name(toolUse.name())
              .input(toolUse._input())
              .build())));
    }
    return MessageParam.builder().role(MessageParam.Role.ASSISTANT).contentOfBlockParams(blocks).build();
  }

  private MessageParam toToolResultParam(Message response) {
    List<ContentBlockParam> toolResults = new ArrayList<>();
    for (var block : response.content()) {
      block.toolUse().ifPresent(toolUse -> {
        log.debug("Dispatching tool_use '{}' (id={})", toolUse.name(), toolUse.id());
        ToolResult result = toolRegistry.execute(toolUse);
        log.debug("Tool '{}' returned isError={}", toolUse.name(), result.isError());
        toolResults.add(ContentBlockParam.ofToolResult(ToolResultBlockParam.builder()
            .toolUseId(toolUse.id())
            .content(result.content())
            .isError(result.isError())
            .build()));
      });
    }
    return MessageParam.builder().role(MessageParam.Role.USER).contentOfBlockParams(toolResults).build();
  }

  /** Same as {@link #toToolResultParam}, but also emits a TOOL_CALL/TOOL_RESULT event per tool. */
  private MessageParam toToolResultParamStreaming(
      Message response, int iteration, String selectedDepartment, FluxSink<AgentStreamEvent> sink) {
    List<ContentBlockParam> toolResults = new ArrayList<>();
    for (var block : response.content()) {
      block.toolUse().ifPresent(toolUse -> {
        log.debug("Dispatching tool_use '{}' (id={})", toolUse.name(), toolUse.id());
        sink.next(AgentStreamEvent.toolCall(iteration, toolUse.name(), toolUse.id(), selectedDepartment));
        ToolResult result = toolRegistry.execute(toolUse);
        log.debug("Tool '{}' returned isError={}", toolUse.name(), result.isError());
        sink.next(AgentStreamEvent.toolResult(
            iteration, toolUse.name(), toolUse.id(), result.content(), result.isError(), selectedDepartment));
        toolResults.add(ContentBlockParam.ofToolResult(ToolResultBlockParam.builder()
            .toolUseId(toolUse.id())
            .content(result.content())
            .isError(result.isError())
            .build()));
      });
    }
    return MessageParam.builder().role(MessageParam.Role.USER).contentOfBlockParams(toolResults).build();
  }

  private String extractPlainText(Message response) {
    return response.content().stream()
        .flatMap(block -> block.text().stream())
        .map(textBlock -> textBlock.text())
        .collect(Collectors.joining("\n"))
        .trim();
  }

  private String extractText(Message response) {
    String text = extractPlainText(response);
    return text.isEmpty() ? "The assistant did not return a text response." : text;
  }
}
