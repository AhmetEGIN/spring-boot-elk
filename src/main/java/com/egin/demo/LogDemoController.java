package com.egin.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class LogDemoController {

    private static final Logger log = LoggerFactory.getLogger(LogDemoController.class);

    @GetMapping("/api/orders/{orderId}")
    public ResponseEntity<String> getOrder(@PathVariable String orderId) {
        String traceId = UUID.randomUUID().toString();
        MDC.put("traceId", traceId);
        MDC.put("orderId", orderId);

        try {
            log.info("Order request received");

            if ("0".equals(orderId)) {
                log.warn("Order not found");
                return ResponseEntity.notFound().build();
            }

            log.debug("Order data will be returned");
            return ResponseEntity.ok("Order " + orderId + " details");
        } catch (Exception e) {
            log.error("Unexpected error while processing order", e);
            return ResponseEntity.internalServerError().build();
        } finally {
            MDC.clear();
        }
    }
}

