package com.chaouki.jms.starter.health;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import com.chaouki.jms.starter.config.JmsManagementProperties;
import com.chaouki.jms.starter.model.JmsListenerInfo;
import com.chaouki.jms.starter.service.JmsManagementService;

import java.util.Map;

/**
 * Health indicator for JMS listeners
 */
@Component("jmsListeners")
public class JmsHealthIndicator implements HealthIndicator {

    private final JmsManagementService managementService;
    private final JmsManagementProperties properties;

    @Autowired
    public JmsHealthIndicator(JmsManagementService managementService,
                             JmsManagementProperties properties) {
        this.managementService = managementService;
        this.properties = properties;
    }

    @Override
    public Health health() {
        try {
            Map<String, JmsListenerInfo> listeners = managementService.getAllListeners();
            
            if (listeners.isEmpty()) {
                return Health.up()
                    .withDetail("message", "No JMS listeners found")
                    .withDetail("total", 0)
                    .build();
            }

            long runningCount = listeners.values().stream()
                .mapToLong(info -> info.getStatus() == JmsListenerInfo.ListenerStatus.RUNNING ? 1 : 0)
                .sum();
            
            long stoppedCount = listeners.values().stream()
                .mapToLong(info -> info.getStatus() == JmsListenerInfo.ListenerStatus.STOPPED ? 1 : 0)
                .sum();
            
            long errorCount = listeners.values().stream()
                .mapToLong(info -> info.getStatus() == JmsListenerInfo.ListenerStatus.ERROR ? 1 : 0)
                .sum();

            Health.Builder healthBuilder = Health.up();
            
            // If any listeners are in error state, mark as DOWN
            if (errorCount > 0) {
                healthBuilder = Health.down();
            }
            // If all listeners are stopped, mark as DOWN
            else if (runningCount == 0 && stoppedCount > 0) {
                healthBuilder = Health.down();
            }

            Health.Builder builder = healthBuilder
                .withDetail("total", listeners.size())
                .withDetail("running", runningCount)
                .withDetail("stopped", stoppedCount)
                .withDetail("error", errorCount);

            if (properties.isIncludeDetails()) {
                // Add details for each listener
                for (Map.Entry<String, JmsListenerInfo> entry : listeners.entrySet()) {
                    JmsListenerInfo info = entry.getValue();
                    builder.withDetail("listener." + entry.getKey(), Map.of(
                        "status", info.getStatus().toString(),
                        "destination", info.getDestination() != null ? info.getDestination() : "unknown",
                        "messagesProcessed", info.getMessagesProcessed(),
                        "errorDetails", info.getErrorDetails() != null ? info.getErrorDetails() : "none"
                    ));
                }
            }

            return builder.build();
            
        } catch (Exception e) {
            return Health.down()
                .withDetail("error", "Failed to check JMS listeners health")
                .withDetail("exception", e.getMessage())
                .build();
        }
    }
}
