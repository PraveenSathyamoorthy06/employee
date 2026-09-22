package com.northstar.employee.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ContextBuilder {

  private static final Logger log = LoggerFactory.getLogger(ContextBuilder.class);
  private static final long MAX_CONTEXT_CHARS = 12000L;
  private static final long MAX_CONTEXT_TOKENS = 2800L;

  private final ContextLoader contextLoader;
  private final ClaudeProperties claudeProperties;

  public ContextBuilder(ContextLoader contextLoader, ClaudeProperties claudeProperties) {
    this.contextLoader = contextLoader;
    this.claudeProperties = claudeProperties;
  }

  public String buildContext(String prompt, String selectedSkill, String selectedMode) {
    return buildContext(prompt, selectedSkill, selectedMode, UUID.randomUUID().toString());
  }

  /**
   * Same as {@link #buildContext(String, String, String)}, but threads a caller-supplied
   * correlation ID into the persisted context audit file instead of minting an independent one,
   * so the audit file can be correlated against the caller's own request-audit log line
   * (Sanity Review Finding F2).
   */
  public String buildContext(String prompt, String selectedSkill, String selectedMode, String correlationId) {
    String normalizedCorrelationId =
        correlationId == null || correlationId.isBlank() ? UUID.randomUUID().toString() : correlationId.trim();
    String normalizedPrompt = prompt == null ? "" : prompt.trim();
    String normalizedSkill = selectedSkill == null || selectedSkill.isBlank() ? "unknown" : selectedSkill.trim();
    String normalizedMode = selectedMode == null || selectedMode.isBlank() ? "default" : selectedMode.trim();

    List<String> layers = new ArrayList<>();
    layers.add("# Organization Context");
    layers.add(contextLoader.getOrgRules());
    layers.add("\n# Project Context");
    layers.add(contextLoader.getProjectRules());
    layers.add("\n# Runtime Guardrails");
    String compactGuardrails = contextLoader.getCompactGuardrail();
    if (!compactGuardrails.isBlank()) {
      layers.add(compactGuardrails);
    }
    layers.add("\n# Metadata");
    layers.add("rules-version: " + claudeProperties.rulesVersion());
    layers.add("selected-skill: " + normalizedSkill);
    layers.add("selected-mode: " + normalizedMode);
    layers.add("request-summary: " + summarizePrompt(normalizedPrompt));

    String finalContext = deduplicateAndTrim(String.join("\n\n", layers));
    if (finalContext.length() > MAX_CONTEXT_CHARS) {
      log.warn(
          "Assembled context exceeded {} chars (actual={}); trimming non-critical metadata",
          MAX_CONTEXT_CHARS,
          finalContext.length());
      finalContext = trimContext(finalContext, MAX_CONTEXT_CHARS);
    }

    persistContext(finalContext, normalizedSkill, normalizedMode, summarizePrompt(normalizedPrompt), normalizedCorrelationId);
    log.info(
        "Built final context with {} chars and rules-version '{}', correlationId={}",
        finalContext.length(),
        claudeProperties.rulesVersion(),
        normalizedCorrelationId);
    return finalContext;
  }

  public String getRulesVersion() {
    return claudeProperties.rulesVersion();
  }

  public List<String> getLoadedLocations() {
    return contextLoader.getLoadedLocations();
  }

  public long estimateTokenCount(String context) {
    if (context == null || context.isBlank()) {
      return 0L;
    }
    return Math.max(1L, Math.round(context.length() / 4.0));
  }

  public boolean exceedsSafeLimit(String context) {
    if (context == null || context.isBlank()) {
      return false;
    }
    return context.length() > MAX_CONTEXT_CHARS || estimateTokenCount(context) > MAX_CONTEXT_TOKENS;
  }

  private String summarizePrompt(String prompt) {
    if (prompt == null || prompt.isBlank()) {
      return "no prompt provided";
    }
    String simplified = prompt.replaceAll("\\s+", " ").trim();
    return simplified.length() <= 240 ? simplified : simplified.substring(0, 237) + "...";
  }

  private String deduplicateAndTrim(String value) {
    if (value == null || value.isBlank()) {
      return "";
    }
    String[] lines = value.split("\\R");
    Set<String> seen = new LinkedHashSet<>();
    List<String> filtered = new ArrayList<>();
    for (String line : lines) {
      if (line == null) {
        continue;
      }
      String trimmed = line.trim();
      if (trimmed.isEmpty()) {
        continue;
      }
      if (seen.add(trimmed)) {
        filtered.add(trimmed);
      }
    }
    return String.join(System.lineSeparator(), filtered);
  }

  private String trimContext(String context, long maxChars) {
    if (context == null || context.length() <= maxChars) {
      return context;
    }
    String trimmed = context.substring(0, (int) Math.min(maxChars, context.length()));
    if (trimmed.endsWith("\n") || trimmed.endsWith("\r")) {
      return trimmed.trim();
    }
    return trimmed;
  }

  private void persistContext(
      String finalContext, String selectedSkill, String selectedMode, String requestSummary, String correlationId) {
    try {
      String requestId = correlationId;
      String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssSSS").withZone(ZoneOffset.UTC).format(Instant.now());
      String shortHash = "";
      try {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(finalContext.getBytes(StandardCharsets.UTF_8));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Math.min(4, hash.length); i++) {
          b.append(String.format("%02x", hash[i]));
        }
        shortHash = b.toString();
      } catch (Exception ignored) {
      }

      Path outputDir = Path.of("logs");
      Files.createDirectories(outputDir);
      Path outputPath = outputDir.resolve(String.format("final-context-%s-%s.txt", timestamp, shortHash));

      StringBuilder audit = new StringBuilder();
      audit.append("# Final Context Audit\n");
      audit.append("request-id: ").append(requestId).append("\n");
      audit.append("timestamp: ").append(timestamp).append("\n");
      audit.append("rules-version: ").append(claudeProperties.rulesVersion()).append("\n");
      audit.append("selected-skill: ").append(selectedSkill).append("\n");
      audit.append("selected-mode: ").append(selectedMode).append("\n");
      audit.append("request-summary: ").append(requestSummary).append("\n");
      audit.append("loaded-locations:\n");
      for (String location : contextLoader.getLoadedLocations()) {
        audit.append("- ").append(location).append("\n");
      }
      audit.append("context-length: ").append(finalContext.length()).append("\n\n");
      audit.append(finalContext);

      Files.writeString(outputPath, audit.toString(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      log.warn("Unable to persist final context log", e);
    }
  }
}
