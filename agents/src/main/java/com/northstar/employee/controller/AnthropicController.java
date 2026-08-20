package com.northstar.employee.controller;

import com.northstar.employee.config.ContextLoader;
import com.northstar.employee.tool.ToolRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/anthropic")
@CrossOrigin(origins = "http://localhost:5173")
public class AnthropicController {
  private static final Logger log = LoggerFactory.getLogger(AnthropicController.class);

  private final ContextLoader guardrailLoader;
  private final ToolRegistry toolRegistry;

  public AnthropicController(ContextLoader guardrailLoader, ToolRegistry toolRegistry) {
    this.guardrailLoader = guardrailLoader;
    this.toolRegistry = toolRegistry;
  }

  @GetMapping("/guardrails")
  public ResponseEntity<Map<String,String>> getGuardrails() {
    String compact = guardrailLoader.getCompactGuardrail();
    return ResponseEntity.ok(Map.of("compact", compact));
  }

  @GetMapping("/tool-metadata")
  public ResponseEntity<Object> getToolMetadata() {
    return ResponseEntity.ok(toolRegistry.getToolMetadataForClient());
  }
}
