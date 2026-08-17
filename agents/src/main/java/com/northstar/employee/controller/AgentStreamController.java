package com.northstar.employee.controller;

import com.northstar.employee.model.AgentReplyRequest;
import com.northstar.employee.model.AgentStreamEvent;
import com.northstar.employee.service.AgenticLoopService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

/**
 * RSocket-over-WebSocket counterpart of {@code POST /api/organization/generate-reply}: streams
 * every intermediate agentic-loop step to the client instead of only the final answer. Runs on
 * the embedded RSocket server (see {@code spring.rsocket.server.*} in application.properties),
 * separate from the Tomcat/MVC server backing the rest of this controller package.
 */
@Controller
public class AgentStreamController {

  private static final Logger log = LoggerFactory.getLogger(AgentStreamController.class);

  private final AgenticLoopService agenticLoopService;

  public AgentStreamController(AgenticLoopService agenticLoopService) {
    this.agenticLoopService = agenticLoopService;
  }

  @MessageMapping("agent.stream")
  public Flux<AgentStreamEvent> streamReply(AgentReplyRequest request) {
    log.info(
        "RSocket agent.stream request: department='{}', model='{}', promptLength={}",
        request.selectedDepartment(),
        request.model(),
        request.prompt() == null ? 0 : request.prompt().length());
    return agenticLoopService.generateReplyStream(
        request.prompt(), request.selectedDepartment(), request.model());
  }
}
