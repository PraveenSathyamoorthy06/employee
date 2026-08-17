//package com.northstar.employee.config;
//
//import io.rsocket.resume.Resume;
//import java.time.Duration;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.boot.rsocket.server.RSocketServerCustomizer;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
///**
// * Enables RSocket session resumption so a client that briefly drops its WebSocket
// * connection (e.g. a network blip mid-stream) can reattach to its in-flight
// * {@code agent.stream} subscription instead of losing it and starting over.
// */
//@Configuration
//public class RSocketConfig {
//
//  private static final Logger log = LoggerFactory.getLogger(RSocketConfig.class);
//
//  private static final Duration RESUME_SESSION_DURATION = Duration.ofMinutes(2);
//
//  @Bean
//  public RSocketServerCustomizer resumeCustomizer() {
//    log.info("Enabling RSocket session resumption with a {} session duration",
//        RESUME_SESSION_DURATION);
//    return server -> server.resume(new Resume().sessionDuration(RESUME_SESSION_DURATION));
//  }
//}
