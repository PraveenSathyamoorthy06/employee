package com.northstar.employee.tool;

import com.northstar.employee.model.RoutingDecision;
import com.northstar.employee.model.ToolRoute;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ToolRouter {
  private static final Logger log = LoggerFactory.getLogger(ToolRouter.class);

  private final ToolRegistry toolRegistry;

  public ToolRouter(ToolRegistry toolRegistry) {
    this.toolRegistry = toolRegistry;
  }

  public ToolRoute route(String prompt) {
    RoutingDecision decision = classify(prompt);
    List<Tool> selected = decision.tools();
    return new ToolRoute(selected, "router=" + decision.skill() + ", mode=" + decision.mode() + ", confidence=" + decision.confidence());
  }

  public RoutingDecision classify(String prompt) {
    if (prompt == null || prompt.isBlank()) {
      return new RoutingDecision(List.of(), "unknown", "execution", 0.0, "empty prompt");
    }

    String normalized = prompt.toLowerCase(Locale.ROOT);
    List<Tool> selected = new ArrayList<>();
    double confidence = 0.0;
    String skill = "unknown";
    String mode = "execution";

    if (normalized.contains("employee") || normalized.contains("person") || normalized.contains("manager") || normalized.contains("who is")) {
      addIfPresent(selected, "search_employee");
      skill = "employee-search";
      confidence = 0.91;
    }

    if (normalized.contains("department") || normalized.contains("budget") || normalized.contains("engagement") || normalized.contains("headcount") || normalized.contains("staffing")) {
      addIfPresent(selected, "get_department_info");
      if (selected.isEmpty() || !"employee-search".equals(skill)) {
        skill = "reporting";
      }
      confidence = Math.max(confidence, 0.88);
    }

    if (normalized.contains("open position") || normalized.contains("job") || normalized.contains("opening") || normalized.contains("hiring") || normalized.contains("recruit")) {
      addIfPresent(selected, "get_open_position");
      if (selected.isEmpty() || !"employee-search".equals(skill)) {
        skill = "workforce-analytics";
      }
      confidence = Math.max(confidence, 0.85);
    }

    if (selected.isEmpty()) {
      return new RoutingDecision(toolRegistry.getTools(), skill, mode, 0.6, "fallback to all tools");
    }

    if (normalized.contains("review") || normalized.contains("compare") || normalized.contains("summarize") || normalized.contains("audit")) {
      mode = "review";
      confidence = Math.min(confidence + 0.05, 0.99);
    }

    Set<String> uniqueTools = new LinkedHashSet<>();
    for (Tool tool : selected) {
      uniqueTools.add(tool.getName());
    }

    List<Tool> ordered = toolRegistry.getTools().stream()
        .filter(tool -> uniqueTools.contains(tool.getName()))
        .sorted(Comparator.comparing(Tool::getName))
        .toList();

    log.info("Router classification: skill={}, mode={}, confidence={}, reason={}, selectedTools={}", skill, mode, confidence, "keyword rules", ordered.stream().map(Tool::getName).toList());
    return new RoutingDecision(ordered, skill, mode, confidence, "matched query keywords");
  }

  private void addIfPresent(List<Tool> selected, String toolName) {
    toolRegistry.getTools().stream()
        .filter(tool -> tool.getName().equals(toolName))
        .findFirst()
        .ifPresent(selected::add);
  }
}
