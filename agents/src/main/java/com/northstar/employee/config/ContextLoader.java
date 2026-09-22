package com.northstar.employee.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

@Component
public record ContextLoader(ClaudeProperties claudeProperties, AppProperties appProperties) {
  private static final Logger log = LoggerFactory.getLogger(ContextLoader.class);

  private static final Map<String, String> CONTENT_CACHE = new ConcurrentHashMap<>();
  private static final Map<String, Long> LAST_MODIFIED_CACHE = new ConcurrentHashMap<>();
  private static final Map<String, String> LOADED_LOCATIONS = new ConcurrentHashMap<>();

  /**
   * Loads Organization Context rules from {@code claude.org-rules-path}. Pre-Phase-0 behavior
   * (unchanged unless {@code claude.org-rules.enabled=true}): when the path resolves to a
   * directory, {@link #loadFromFileSystem} throws {@link IOException}, which {@link #load}
   * catches and logs as a WARN, returning {@code ""}. Work Item 1 fix, opt-in via the flag:
   * mirror {@link #getCompactGuardrail()}'s directory-walk so a directory path aggregates all
   * regular files instead of silently returning nothing.
   */
  public String getOrgRules() {
    String path = claudeProperties.orgRulesPath();
    if (!claudeProperties.orgRules().enabled()) {
      return load(path);
    }
    return loadOrgRulesWithDirectorySupport(path);
  }

  private String loadOrgRulesWithDirectorySupport(String location) {
    if (location == null || location.isBlank()) {
      return "";
    }
    String trimmed = location.trim();
    Path resolved = resolvePath(trimmed);
    if (resolved == null || !Files.isDirectory(resolved)) {
      return load(location);
    }

    List<String> parts = new ArrayList<>();
    try (Stream<Path> stream = Files.walk(resolved)) {
      stream
          .filter(Files::isRegularFile)
          .sorted()
          .forEach(
              filePath -> {
                try {
                  parts.add(Files.readString(filePath, StandardCharsets.UTF_8));
                } catch (IOException e) {
                  log.warn("Failed to read org rules file '{}': {}", filePath, e.getMessage());
                }
              });
    } catch (IOException e) {
      log.warn("Failed to walk org rules directory '{}': {}", trimmed, e.getMessage());
      return "";
    }

    String content = String.join("\n", parts);
    LOADED_LOCATIONS.put(trimmed, trimmed);
    log.info(
        "Loaded org rules directory '{}': {} files, {} chars", trimmed, parts.size(), content.length());
    return content;
  }

  public String getProjectRules() {
    return load(claudeProperties.projectRulesPath());
  }

  public List<String> getLoadedLocations() {
    return new ArrayList<>(LOADED_LOCATIONS.values());
  }

  private static final AtomicReference<List<String>> GUARDRAILS = new AtomicReference<>();

  public String getCompactGuardrail() {
    List<String> cached = GUARDRAILS.get();
    if (cached != null && !cached.isEmpty()) {
      return String.join("\n", cached);
    }

    List<String> loaded = new ArrayList<>();
    ObjectMapper mapper = new ObjectMapper();

    // try external path first
    String external = claudeProperties.orgRulesPath();
    if (external != null && !external.isBlank()) {
      try {
        Path p = external.startsWith("file:") ? Path.of(URI.create(external)) : Path.of(external);
        if (!p.isAbsolute()) {
          p = appProperties.repoRootPath().resolve(p);
        }
        if (Files.exists(p)) {
          if (Files.isDirectory(p)) {
            try (Stream<Path> stream = Files.walk(p)) {
              stream
                  .filter(Files::isRegularFile)
                  .forEach(fp -> {
                      try {
                          loaded.add(
                              Files.readString(fp, StandardCharsets.UTF_8)
                          );
                      } catch (Exception e) {
                          log.warn("Failed to read {}", fp, e);
                      }
                  });
            }
          } else {
            String content = Files.readString(p, StandardCharsets.UTF_8);
            // try parse json compact node
            try {
              JsonNode root = mapper.readTree(content);
              JsonNode compact = root.get("compact");
              if (compact != null && compact.isArray()) {
                compact.forEach(n -> loaded.add(n.asText()));
              } else {
                loaded.add(content);
              }
            } catch (Exception e) {
              loaded.add(content);
            }
          }
        }
      } catch (Exception e) {
        log.debug("External guardrails load failed: {}", e.getMessage());
      }
    }

    // fallback to classpath anthopic->guardrails.json
    if (loaded.isEmpty()) {
      try (InputStream is = new ClassPathResource("anthropic/guardrails.json").getInputStream()) {
        String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        JsonNode root = mapper.readTree(content);
        JsonNode compact = root.get("compact");
        if (compact != null && compact.isArray()) {
          compact.forEach(n -> loaded.add(n.asText()));
        } else {
          if (!content.isBlank()) loaded.add(content);
        }
      } catch (Exception e) {
        log.debug("Classpath guardrails not found: {}", e.getMessage());
      }
    }

    GUARDRAILS.set(List.copyOf(loaded));
    return String.join("\n", loaded);
  }

  public String load(String location) {
    if (location == null || location.isBlank()) {
      return "";
    }

    String trimmed = location.trim();
    String cached = CONTENT_CACHE.get(trimmed);
    if (cached != null && isFresh(trimmed)) {
      log.debug("Using cached context for '{}', {} chars", trimmed, cached.length());
      return cached;
    }

    try {
      String content;
      if (trimmed.startsWith("classpath:")) {
        content = loadFromClasspath(trimmed);
      } else {
        content = loadFromFileSystem(trimmed);
      }

      if (content == null || content.isBlank()) {
        log.warn("No content loaded for context location '{}'. Returning empty string.", trimmed);
        return "";
      }

      CONTENT_CACHE.put(trimmed, content);
      LOADED_LOCATIONS.put(trimmed, trimmed);
      if (trimmed.startsWith("file:") || !trimmed.startsWith("classpath:")) {
        Path resolved = resolvePath(trimmed);
        if (resolved != null && Files.exists(resolved)) {
          LAST_MODIFIED_CACHE.put(trimmed, Files.getLastModifiedTime(resolved).toMillis());
        }
      }
      log.info("Loaded context source '{}': {} chars", trimmed, content.length());
      return content;
    } catch (IOException | IllegalArgumentException e) {
      log.warn("Failed to load context source '{}': {} ({})", trimmed, e.getClass().getSimpleName(), e.getMessage(), e);
      return "";
    }
  }

  private String loadFromClasspath(String location) throws IOException {
    String resourcePath = location.substring("classpath:".length());
    ClassPathResource resource = new ClassPathResource(resourcePath);
    if (!resource.exists()) {
      log.warn("Classpath resource '{}' was not found.", resourcePath);
      return "";
    }
    try (InputStream inputStream = resource.getInputStream()) {
      return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private String loadFromFileSystem(String location) throws IOException {
    Path resolved = resolvePath(location);
    if (resolved == null) {
      log.warn("Resolved context path was null for '{}'.", location);
      return "";
    }
    if (!Files.exists(resolved)) {
      log.warn("Context file '{}' does not exist.", resolved);
      return "";
    }
    return Files.readString(resolved, StandardCharsets.UTF_8);
  }

  private Path resolvePath(String location) {
    String trimmed = location.trim();
    Path resolved = trimmed.startsWith("file:") ? Path.of(URI.create(trimmed)) : Path.of(trimmed);
    if (Files.exists(resolved)) {
      return resolved;
    }
    if (!resolved.isAbsolute()) {
      Path candidate = appProperties.repoRootPath().resolve(resolved);
      if (Files.exists(candidate)) {
        return candidate;
      }
    }
    return resolved;
  }

  private boolean isFresh(String location) {
    if (location == null || location.isBlank() || location.startsWith("classpath:")) {
      return true;
    }
    Path resolved = resolvePath(location);
    if (resolved == null || !Files.exists(resolved)) {
      return false;
    }
    try {
      Long lastModified = LAST_MODIFIED_CACHE.get(location);
      long current = Files.getLastModifiedTime(resolved).toMillis();
      return lastModified != null && lastModified == current;
    } catch (IOException e) {
      log.debug("Unable to refresh cache state for '{}': {}", location, e.getMessage());
      return false;
    }
  }
}
