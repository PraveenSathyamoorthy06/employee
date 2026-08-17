package com.northstar.employee.enums;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mirrors the Claude API's {@code stop_reason} values, decoupled from the Anthropic
 * SDK's own {@code StopReason} type so the rest of the codebase never depends on it
 * directly — only {@link #fromApiValue(String)} needs to know the wire values.
 */
public enum StopReason {
  /** Claude finished its response naturally. */
  END_TURN,
  /** Hit the requested {@code max_tokens} limit. */
  MAX_TOKENS,
  /** Hit a custom stop sequence. */
  STOP_SEQUENCE,
  /** Claude wants to call one or more tools. */
  TOOL_USE,
  /** Server-side tool loop paused and can be resumed. */
  PAUSE_TURN,
  /** Claude refused to respond for safety reasons. */
  REFUSAL,
  /** Any value not recognized above. */
  UNKNOWN;

  private static final Logger log = LoggerFactory.getLogger(StopReason.class);

  public static StopReason fromApiValue(String value) {
    if (value == null) {
      log.debug("No stop_reason provided by the API; defaulting to UNKNOWN");
      return UNKNOWN;
    }
    StopReason resolved = switch (value) {
      case "end_turn" -> END_TURN;
      case "max_tokens" -> MAX_TOKENS;
      case "stop_sequence" -> STOP_SEQUENCE;
      case "tool_use" -> TOOL_USE;
      case "pause_turn" -> PAUSE_TURN;
      case "refusal" -> REFUSAL;
      default -> UNKNOWN;
    };
    if (resolved == UNKNOWN) {
      log.debug("Unrecognized stop_reason value '{}' from the API; mapped to UNKNOWN", value);
    }
    return resolved;
  }
}
