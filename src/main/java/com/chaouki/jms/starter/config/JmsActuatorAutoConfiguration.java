package com.chaouki.jms.starter.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.autoconfigure.endpoint.condition.ConditionalOnAvailableEndpoint;
import org.springframework.boot.actuate.autoconfigure.health.ConditionalOnEnabledHealthIndicator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jms.config.JmsListenerEndpointRegistry;
import org.springframework.jms.listener.MessageListenerContainer;

import com.chaouki.jms.starter.endpoint.JmsActuatorEndpoint;
import com.chaouki.jms.starter.health.JmsHealthIndicator;
import com.chaouki.jms.starter.service.JmsListenerDiscoveryService;
import com.chaouki.jms.starter.service.JmsManagementService;

/**
* Auto-configuration for JMS Actuator functionality
*/
@AutoConfiguration
@ConditionalOnClass({MessageListenerContainer.class, JmsListenerEndpointRegistry.class})
@ConditionalOnProperty(prefix = "management.jms", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(JmsManagementProperties.class)
public class JmsActuatorAutoConfiguration {

private static final Logger logger = LoggerFactory.getLogger(JmsActuatorAutoConfiguration.class);

public JmsActuatorAutoConfiguration() {
    logger.info("JMS Actuator Auto-Configuration activated");
}

@Bean
@ConditionalOnMissingBean
@ConditionalOnClass(JmsListenerEndpointRegistry.class)
public JmsListenerDiscoveryService jmsListenerDiscoveryService(
        ApplicationContext applicationContext,
        JmsListenerEndpointRegistry endpointRegistry) {
    logger.debug("Creating JmsListenerDiscoveryService bean");
    return new JmsListenerDiscoveryService(applicationContext, endpointRegistry);
}

@Bean
@ConditionalOnMissingBean
public JmsManagementService jmsManagementService(
        JmsListenerDiscoveryService discoveryService,
        JmsManagementProperties properties) {
    logger.debug("Creating JmsManagementService bean");
    return new JmsManagementService(discoveryService, properties);
}

@Bean
@ConditionalOnAvailableEndpoint
@ConditionalOnMissingBean
public JmsActuatorEndpoint jmsActuatorEndpoint(JmsManagementService managementService) {
    logger.debug("Creating JmsActuatorEndpoint bean");
    return new JmsActuatorEndpoint(managementService);
}

@Bean
@ConditionalOnEnabledHealthIndicator("jmsListeners")
@ConditionalOnMissingBean(name = "jmsListenersHealthIndicator")
public JmsHealthIndicator jmsListenersHealthIndicator(
        JmsManagementService managementService,
        JmsManagementProperties properties) {
    logger.debug("Creating JmsHealthIndicator bean");
    return new JmsHealthIndicator(managementService, properties);
}
}