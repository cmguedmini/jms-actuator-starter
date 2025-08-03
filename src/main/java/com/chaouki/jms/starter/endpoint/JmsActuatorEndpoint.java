package com.chaouki.jms.starter.endpoint;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.endpoint.annotation.DeleteOperation;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.Selector;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import com.chaouki.jms.starter.model.JmsListenerInfo;
import com.chaouki.jms.starter.service.JmsManagementService;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Actuator endpoint for JMS management
 */
@Component
@Endpoint(id = "jms")
public class JmsActuatorEndpoint {

    private final JmsManagementService managementService;

    @Autowired
    public JmsActuatorEndpoint(JmsManagementService managementService) {
        this.managementService = managementService;
    }

    /**
     * Get all JMS listeners
     * GET /actuator/jms
     */
    @ReadOperation
    public Map<String, Object> getAllListeners() {
        Map<String, Object> response = new HashMap<>();
        Map<String, JmsListenerInfo> listeners = managementService.getAllListeners();
        
        response.put("listeners", listeners);
        response.put("total", listeners.size());
        response.put("running", listeners.values().stream()
            .mapToLong(info -> info.getStatus() == JmsListenerInfo.ListenerStatus.RUNNING ? 1 : 0)
            .sum());
        response.put("stopped", listeners.values().stream()
            .mapToLong(info -> info.getStatus() == JmsListenerInfo.ListenerStatus.STOPPED ? 1 : 0)
            .sum());
        response.put("error", listeners.values().stream()
            .mapToLong(info -> info.getStatus() == JmsListenerInfo.ListenerStatus.ERROR ? 1 : 0)
            .sum());
        
        return response;
    }

    /**
     * Get specific JMS listener
     * GET /actuator/jms/{listenerId}
     */
    @ReadOperation
    public JmsListenerInfo getListener(@Selector String listenerId) {
        return managementService.getListener(listenerId);
    }

    /**
     * Start JMS listener(s)
     * POST /actuator/jms (start all)
     * POST /actuator/jms/{listenerId} (start specific)
     */
    @WriteOperation
    public Map<String, Object> startListeners(@Nullable @Selector String listenerId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (listenerId != null) {
                // Start specific listener
                CompletableFuture<Boolean> future = managementService.startListener(listenerId);
                Boolean result = future.get(5, TimeUnit.SECONDS);
                
                response.put("operation", "start");
                response.put("listenerId", listenerId);
                response.put("success", result);
                response.put("message", result ? "Listener started successfully" : "Failed to start listener");
            } else {
                // Start all listeners
                CompletableFuture<Map<String, Boolean>> future = managementService.startAllListeners();
                Map<String, Boolean> results = future.get(30, TimeUnit.SECONDS);
                
                response.put("operation", "start-all");
                response.put("results", results);
                response.put("total", results.size());
                response.put("successful", results.values().stream().mapToLong(r -> r ? 1 : 0).sum());
                response.put("failed", results.values().stream().mapToLong(r -> r ? 0 : 1).sum());
            }
        } catch (Exception e) {
            response.put("operation", listenerId != null ? "start" : "start-all");
            response.put("success", false);
            response.put("error", e.getMessage());
        }
        
        return response;
    }

    /**
     * Restart JMS listener
     * POST /actuator/jms/{listenerId}/restart
     */
    @WriteOperation
    public Map<String, Object> restartListener(@Selector String listenerId, @Selector String action) {
        Map<String, Object> response = new HashMap<>();
        
        if (!"restart".equals(action)) {
            response.put("error", "Invalid action. Use 'restart'");
            return response;
        }
        
        try {
            CompletableFuture<Boolean> future = managementService.restartListener(listenerId);
            Boolean result = future.get(10, TimeUnit.SECONDS);
            
            response.put("operation", "restart");
            response.put("listenerId", listenerId);
            response.put("success", result);
            response.put("message", result ? "Listener restarted successfully" : "Failed to restart listener");
        } catch (Exception e) {
            response.put("operation", "restart");
            response.put("listenerId", listenerId);
            response.put("success", false);
            response.put("error", e.getMessage());
        }
        
        return response;
    }

    /**
     * Stop JMS listener(s)
     * DELETE /actuator/jms (stop all)
     * DELETE /actuator/jms/{listenerId} (stop specific)
     */
    @DeleteOperation
    public Map<String, Object> stopListeners(@Nullable @Selector String listenerId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (listenerId != null) {
                // Stop specific listener
                CompletableFuture<Boolean> future = managementService.stopListener(listenerId);
                Boolean result = future.get(5, TimeUnit.SECONDS);
                
                response.put("operation", "stop");
                response.put("listenerId", listenerId);
                response.put("success", result);
                response.put("message", result ? "Listener stopped successfully" : "Failed to stop listener");
            } else {
                // Stop all listeners
                CompletableFuture<Map<String, Boolean>> future = managementService.stopAllListeners();
                Map<String, Boolean> results = future.get(30, TimeUnit.SECONDS);
                
                response.put("operation", "stop-all");
                response.put("results", results);
                response.put("total", results.size());
                response.put("successful", results.values().stream().mapToLong(r -> r ? 1 : 0).sum());
                response.put("failed", results.values().stream().mapToLong(r -> r ? 0 : 1).sum());
            }
        } catch (Exception e) {
            response.put("operation", "restart");
            response.put("listenerId", listenerId);
            response.put("success", false);
            response.put("error", e.getMessage());
        }
        
        return response;
    }
}
