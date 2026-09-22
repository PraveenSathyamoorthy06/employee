package com.northstar.employee.tool;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Turns a {@link RawRoutingOutput} into a trusted {@link RouterResponse}: agent, mode, skill,
 * and tool names are checked for existence against {@link DefinitionSource}s / {@link
 * ToolRegistry} and unknown names are dropped rather than passed through. {@code contexts} is
 * intentionally left unvalidated (Architecture Review Finding B1) — only size-bounded, inside
 * {@code RouterResponse} itself. Mode validation is existence-only, not an authorization check
 * (Finding I1): an unknown mode falls back to {@code "execution"}, the same default {@code
 * ToolRouter} already uses for the keyword fallback path.
 */
@Component
public class RoutingValidator {

  private static final Logger log = LoggerFactory.getLogger(RoutingValidator.class);
  private static final String DEFAULT_MODE = "execution";

  private final DefinitionSource agentSource;
  private final DefinitionSource modeSource;
  private final DefinitionSource skillSource;
  private final ToolRegistry toolRegistry;

  public RoutingValidator(
      AgentDefinitionSource agentSource,
      ModeDefinitionSource modeSource,
      SkillDefinitionSource skillSource,
      ToolRegistry toolRegistry) {
    this.agentSource = agentSource;
    this.modeSource = modeSource;
    this.skillSource = skillSource;
    this.toolRegistry = toolRegistry;
  }

  public RouterResponse validate(RawRoutingOutput raw) {
    Set<String> knownAgents = agentSource.knownNames();
    Set<String> knownModes = modeSource.knownNames();
    Set<String> knownSkills = skillSource.knownNames();
    Set<String> knownTools =
        toolRegistry.getTools().stream().map(Tool::getName).collect(Collectors.toUnmodifiableSet());

    String primaryAgent = knownAgents.contains(raw.primaryAgent()) ? raw.primaryAgent() : "";
    List<String> secondaryAgents = filterKnown(raw.secondaryAgents(), knownAgents, "agent");
    List<String> skills = filterKnown(raw.skills(), knownSkills, "skill");
    List<String> tools = filterKnown(raw.tools(), knownTools, "tool");

    String mode = raw.mode();
    if (mode == null || !isKnownMode(mode, knownModes)) {
      log.debug("Unknown or missing mode '{}' from routing output; defaulting to '{}'", mode, DEFAULT_MODE);
      mode = DEFAULT_MODE;
    }

    return new RouterResponse(
        raw.intent(),
        mode,
        skills,
        tools,
        raw.confidence(),
        raw.reason(),
        primaryAgent,
        secondaryAgents,
        raw.contexts(),
        raw.confidenceBreakdown(),
        1,
        raw.source());
  }

  /**
   * {@code RoutingDecision}/{@code RawRoutingOutput} use bare mode names ({@code "execution"},
   * {@code "review"}, {@code "default"}), while {@code .claude/modes/*.md} filenames carry a
   * {@code -mode} suffix ({@code "execution-mode.md"}). Both forms are accepted so this
   * pre-existing naming mismatch doesn't force every routed mode back to the default.
   */
  private boolean isKnownMode(String mode, Set<String> knownModes) {
    return knownModes.contains(mode) || knownModes.contains(mode + "-mode");
  }

  private List<String> filterKnown(List<String> candidates, Set<String> known, String kind) {
    if (candidates == null || candidates.isEmpty()) {
      return List.of();
    }
    List<String> valid = new java.util.ArrayList<>();
    for (String candidate : candidates) {
      if (known.contains(candidate)) {
        valid.add(candidate);
      } else {
        log.debug("Dropping unknown {} name '{}' from routing output", kind, candidate);
      }
    }
    return List.copyOf(valid);
  }
}
