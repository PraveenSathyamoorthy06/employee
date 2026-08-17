package com.northstar.employee.tool;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.ToolUseBlock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Discovers every {@link Tool} bean, exposes them as Claude API tool definitions, and
 * dispatches {@code tool_use} calls by name. Adding a new tool is just a new
 * {@code @Component implements Tool} — no changes here are needed.
 */
@Component
public class ToolRegistry {

  private static final Logger log = LoggerFactory.getLogger(ToolRegistry.class);

  private final Map<String, Tool> toolsByName;

  public ToolRegistry(List<Tool> tools) {
    this.toolsByName = tools.stream()
        .collect(Collectors.toUnmodifiableMap(Tool::getName, tool -> tool));
  }

  public List<Tool> getTools() {
    return List.copyOf(toolsByName.values());
  }

  /** Builds the Claude API {@code tools} definitions for every registered tool. */
  public List<com.anthropic.models.messages.Tool> toApiTools() {
    return toolsByName.values().stream().map(this::toApiTool).toList();
  }

  private com.anthropic.models.messages.Tool toApiTool(Tool tool) {
    com.anthropic.models.messages.Tool.InputSchema.Properties.Builder propertiesBuilder =
        com.anthropic.models.messages.Tool.InputSchema.Properties.builder();
    for (Map.Entry<String, Object> entry : tool.getInputSchema().entrySet()) {
      propertiesBuilder.putAdditionalProperty(entry.getKey(), JsonValue.from(entry.getValue()));
    }
    
    log.info("Registering tool {}", tool.getName());

    return com.anthropic.models.messages.Tool.builder()
        .name(tool.getName())
        .description(tool.getDescription())
        .inputSchema(com.anthropic.models.messages.Tool.InputSchema.builder()
            .properties(propertiesBuilder.build())
            .required(tool.getRequiredParameters())
            .build())
        .build();
  }

  /** Executes the named tool against a parsed {@code tool_use} block, never throwing. */
  public ToolResult execute(ToolUseBlock toolUseBlock) {
    log.info("Executing tool '{}'", toolUseBlock.name());
    Tool tool = toolsByName.get(toolUseBlock.name());
    if (tool == null) {
      log.warn("Unknown tool requested: {}", toolUseBlock.name());
      return ToolResult.error("Unknown tool requested: " + toolUseBlock.name());
    }
    try {
      Map<String, Object> input = toInputMap(toolUseBlock._input());
      log.debug("Tool '{}' input: {}", tool.getName(), input);
      ToolResult result = tool.execute(input);
      log.debug("Tool '{}' result: isError={}, content={}",
          tool.getName(), result.isError(), result.content());
      return result;
    } catch (Exception e) {
      log.error("Tool '{}' threw an exception", tool.getName(), e);
      return ToolResult.error("Tool '" + tool.getName() + "' failed: " + e.getMessage());
    }
  }


  @SuppressWarnings("unchecked")
  private Map<String, Object> toInputMap(JsonValue input) {
      Optional<?> objectOpt = input.asObject();

      if (objectOpt.isEmpty()) {
          return Map.of();
      }

      Map<String, JsonValue> fields =
          (Map<String, JsonValue>) objectOpt.get();

      Map<String, Object> result = new LinkedHashMap<>();

      fields.forEach((key, value) ->
          result.put(key, toJavaValue(value)));

      return result;
  }
  
  private Object toJavaValue(JsonValue value) {
    if (value.asString().isPresent()) {
      return value.asString().get();
    }
    if (value.asNumber().isPresent()) {
      return value.asNumber().get();
    }
    if (value.asBoolean().isPresent()) {
      return value.asBoolean().get();
    }
    if (value.asObject().isPresent()) {
      return toInputMap(value);
    }
    if (value.asArray().isPresent()) {
        List<JsonValue> array =
            (List<JsonValue>) value.asArray().get();

        return array.stream()
            .map(this::toJavaValue)
            .collect(Collectors.toList());
    	    
    }
    return null;
  }
}
