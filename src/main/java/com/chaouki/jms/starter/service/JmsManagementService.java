package com.chaouki.jms.starter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.listener.MessageListenerContainer;
import org.springframework.stereotype.Service;

import com.chaouki.jms.starter.config.JmsManagementProperties;
import com.chaouki.jms.starter.model.JmsListenerInfo;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Service to manage JMS listeners (start/stop/restart)
 */
@Service
public class JmsManagementService {

    private static final Logger logger = LoggerFactory.getLogger(JmsManagementService.class);
    
    private final JmsListenerDiscoveryService discoveryService;
    private final JmsManagementProperties properties;

    @Autowired
    public JmsManagementService(JmsListenerDiscoveryService discoveryService,
                               JmsManagementProperties properties) {
        this.discoveryService = discoveryService;
        this.properties = properties;
    }

    /**
     * Start a JMS listener
     */
    public CompletableFuture<Boolean> startListener(String listenerId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                MessageListenerContainer container = discoveryService.getListenerContainer(listenerId);
                if (container == null) {
                    logger.warn("Listener container not found: {}", listenerId);
                    return false;
                }

                if (!container.isRunning()) {
                    container.start();
                    
                    // Update listener info
                    JmsListenerInfo info = discoveryService.getListener(listenerId);
                    if (info != null) {
                        info.setStatus(JmsListenerInfo.ListenerStatus.RUNNING);
                        info.setLastStarted(LocalDateTime.now());
                        info.setErrorDetails(null);
                    }
                    
                    logger.info("Started JMS listener: {}", listenerId);
                    return true;
                } else {
                    logger.info("JMS listener already running: {}", listenerId);
                    return true;
                }
            } catch (Exception e) {
                logger.error("Failed to start JMS listener: {}", listenerId, e);
                
                // Update error info
                JmsListenerInfo info = discoveryService.getListener(listenerId);
                if (info != null) {
                    info.setStatus(JmsListenerInfo.ListenerStatus.ERROR);
                    info.setErrorDetails(e.getMessage());
                }
                
                return false;
            }
        }).orTimeout(properties.getOperationTimeout(), TimeUnit.MILLISECONDS)
          .exceptionally(throwable -> {
              logger.error("Timeout starting JMS listener: {}", listenerId, throwable);
              return false;
          });
    }

    /**
     * Stop a JMS listener
     */
    public CompletableFuture<Boolean> stopListener(String listenerId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                MessageListenerContainer container = discoveryService.getListenerContainer(listenerId);
                if (container == null) {
                    logger.warn("Listener container not found: {}", listenerId);
                    return false;
                }

                if (container.isRunning()) {
                    container.stop();
                    
                    // Update listener info
                    JmsListenerInfo info = discoveryService.getListener(listenerId);
                    if (info != null) {
                        info.setStatus(JmsListenerInfo.ListenerStatus.STOPPED);
                        info.setLastStopped(LocalDateTime.now());
                        info.setErrorDetails(null);
                    }
                    
                    logger.info("Stopped JMS listener: {}", listenerId);
                    return true;
                } else {
                    logger.info("JMS listener already stopped: {}", listenerId);
                    return true;
                }
            } catch (Exception e) {
                logger.error("Failed to stop JMS listener: {}", listenerId, e);
                
                // Update error info
                JmsListenerInfo info = discoveryService.getListener(listenerId);
                if (info != null) {
                    info.setStatus(JmsListenerInfo.ListenerStatus.ERROR);
                    info.setErrorDetails(e.getMessage());
                }
                
                return false;
            }
        }).orTimeout(properties.getOperationTimeout(), TimeUnit.MILLISECONDS)
          .exceptionally(throwable -> {
              logger.error("Timeout stopping JMS listener: {}", listenerId, throwable);
              return false;
          });
    }

    /**
     * Restart a JMS listener
     */
    public CompletableFuture<Boolean> restartListener(String listenerId) {
        return stopListener(listenerId)
            .thenCompose(stopped -> {
                if (stopped) {
                    // Wait a bit before starting
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return startListener(listenerId);
                } else {
                    return CompletableFuture.completedFuture(false);
                }
            });
    }

    /**
     * Start all listeners
     */
    public CompletableFuture<Map<String, Boolean>> startAllListeners() {
        Map<String, JmsListenerInfo> listeners = discoveryService.getAllListeners();
        
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Boolean> results = new java.util.concurrent.ConcurrentHashMap<>();
            
            listeners.keySet().parallelStream().forEach(listenerId -> {
                try {
                    Boolean result = startListener(listenerId).get(properties.getOperationTimeout(), TimeUnit.MILLISECONDS);
                    results.put(listenerId, result);
                } catch (Exception e) {
                    logger.error("Failed to start listener: {}", listenerId, e);
                    results.put(listenerId, false);
                }
            });
            
            return results;
        });
    }

    /**
     * Stop all listeners
     */
    public CompletableFuture<Map<String, Boolean>> stopAllListeners() {
        Map<String, JmsListenerInfo> listeners = discoveryService.getAllListeners();
        
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Boolean> results = new java.util.concurrent.ConcurrentHashMap<>();
            
            listeners.keySet().parallelStream().forEach(listenerId -> {
                try {
                    Boolean result = stopListener(listenerId).get(properties.getOperationTimeout(), TimeUnit.MILLISECONDS);
                    results.put(listenerId, result);
                } catch (Exception e) {
                    logger.error("Failed to stop listener: {}", listenerId, e);
                    results.put(listenerId, false);
                }
            });
            
            return results;
        });
    }

    /**
     * Get all listeners info
     */
    public Map<String, JmsListenerInfo> getAllListeners() {
        return discoveryService.getAllListeners();
    }

    /**
     * Get specific listener info
     */
    public JmsListenerInfo getListener(String listenerId) {
        return discoveryService.getListener(listenerId);
    }
}
