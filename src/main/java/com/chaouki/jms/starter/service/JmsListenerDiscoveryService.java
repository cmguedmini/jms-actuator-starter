package com.chaouki.jms.starter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.config.JmsListenerEndpointRegistry;
import org.springframework.jms.listener.MessageListenerContainer;
import org.springframework.stereotype.Service;

import com.chaouki.jms.starter.model.JmsListenerInfo;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service to discover and manage JMS listeners
 */
@Service
public class JmsListenerDiscoveryService {

    private static final Logger logger = LoggerFactory.getLogger(JmsListenerDiscoveryService.class);
    
    private final ApplicationContext applicationContext;
    private final JmsListenerEndpointRegistry endpointRegistry;
    private final Map<String, JmsListenerInfo> listeners = new ConcurrentHashMap<>();

    @Autowired
    public JmsListenerDiscoveryService(ApplicationContext applicationContext,
                                     JmsListenerEndpointRegistry endpointRegistry) {
        this.applicationContext = applicationContext;
        this.endpointRegistry = endpointRegistry;
        discoverListeners();
    }
    
    // Constructor for testing
    public JmsListenerDiscoveryService() {
        this.applicationContext = null;
        this.endpointRegistry = null;
    }

    /**
     * Discover all JMS listeners in the application context
     */
    public void discoverListeners() {
        logger.info("Starting JMS listener discovery...");
        
        Map<String, Object> beansWithJmsListeners = applicationContext.getBeansWithAnnotation(org.springframework.stereotype.Component.class);
        beansWithJmsListeners.putAll(applicationContext.getBeansWithAnnotation(org.springframework.stereotype.Service.class));
        
        for (Map.Entry<String, Object> entry : beansWithJmsListeners.entrySet()) {
            String beanName = entry.getKey();
            Object bean = entry.getValue();
            
            Method[] methods = bean.getClass().getDeclaredMethods();
            for (Method method : methods) {
                if (method.isAnnotationPresent(JmsListener.class)) {
                    JmsListener jmsListener = method.getAnnotation(JmsListener.class);
                    registerListener(beanName, method, jmsListener);
                }
            }
        }
        
        // Also discover from endpoint registry
        discoverFromEndpointRegistry();
        
        logger.info("JMS listener discovery completed. Found {} listeners", listeners.size());
    }

    private void registerListener(String beanName, Method method, JmsListener jmsListener) {
        String listenerId = jmsListener.id().isEmpty() ? 
            beanName + "." + method.getName() : jmsListener.id();
        
        // Get destination safely - Spring JMS destination() can be String or String[]
        String destination = extractDestination(jmsListener);
        
        JmsListenerInfo info = new JmsListenerInfo(listenerId, destination);
        info.setBeanName(beanName);
        info.setMethodName(method.getName());
        info.setContainerFactory(jmsListener.containerFactory());
        
        listeners.put(listenerId, info);
        logger.debug("Registered JMS listener: {} for destination(s): {}", listenerId, destination);
    }
    
    /**
     * Extract destination from JmsListener annotation safely
     */
    private String extractDestination(JmsListener jmsListener) {
        try {
            // Use reflection to handle different Spring versions
            Method destinationMethod = JmsListener.class.getMethod("destination");
            Object destValue = destinationMethod.invoke(jmsListener);
            
            if (destValue instanceof String[]) {
                String[] destinations = (String[]) destValue;
                return destinations.length > 0 ? String.join(", ", destinations) : "unknown";
            } else if (destValue instanceof String) {
                String dest = (String) destValue;
                return !dest.isEmpty() ? dest : "unknown";
            } else {
                return "unknown";
            }
        } catch (Exception e) {
            logger.warn("Could not extract destination from JmsListener annotation", e);
            return "unknown";
        }
    }

    private void discoverFromEndpointRegistry() {
        Collection<String> listenerContainerIds = endpointRegistry.getListenerContainerIds();
        for (String containerId : listenerContainerIds) {
            MessageListenerContainer container = endpointRegistry.getListenerContainer(containerId);
            if (container != null && !listeners.containsKey(containerId)) {
                JmsListenerInfo info = new JmsListenerInfo(containerId, "discovered");
                info.setStatus(container.isRunning() ? 
                    JmsListenerInfo.ListenerStatus.RUNNING : 
                    JmsListenerInfo.ListenerStatus.STOPPED);
                listeners.put(containerId, info);
            }
        }
    }

    /**
     * Get all discovered listeners
     */
    public Map<String, JmsListenerInfo> getAllListeners() {
        updateListenerStatuses();
        return new HashMap<>(listeners);
    }

    /**
     * Get specific listener by ID
     */
    public JmsListenerInfo getListener(String listenerId) {
        updateListenerStatus(listenerId);
        return listeners.get(listenerId);
    }

    /**
     * Update status of all listeners
     */
    private void updateListenerStatuses() {
        listeners.keySet().forEach(this::updateListenerStatus);
    }

    /**
     * Update status of specific listener
     */
    private void updateListenerStatus(String listenerId) {
        MessageListenerContainer container = endpointRegistry.getListenerContainer(listenerId);
        if (container != null) {
            JmsListenerInfo info = listeners.get(listenerId);
            if (info != null) {
                try {
                    info.setStatus(container.isRunning() ? 
                        JmsListenerInfo.ListenerStatus.RUNNING : 
                        JmsListenerInfo.ListenerStatus.STOPPED);
                    info.setErrorDetails(null);
                } catch (Exception e) {
                    info.setStatus(JmsListenerInfo.ListenerStatus.ERROR);
                    info.setErrorDetails(e.getMessage());
                }
            }
        }
    }

    /**
     * Get listener container by ID
     */
    public MessageListenerContainer getListenerContainer(String listenerId) {
        return endpointRegistry.getListenerContainer(listenerId);
    }
}