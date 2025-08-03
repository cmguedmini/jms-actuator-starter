package com.chaouki.jms.starter;

import org.apache.activemq.broker.BrokerService;
import org.apache.activemq.spring.ActiveMQConnectionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.config.JmsListenerEndpointRegistry;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.test.context.TestPropertySource;

import com.chaouki.jms.starter.service.JmsListenerDiscoveryService;

import javax.jms.ConnectionFactory;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for JMS Actuator functionality
 */
@SpringBootTest(classes = {
    JmsActuatorTest.TestConfig.class,
    JmsActuatorAutoConfiguration.class,
    JmsActuatorTest.TestJmsListener.class
})
@TestPropertySource(properties = {
    "management.jms.enabled=true",
    "management.jms.auto-discover=true",
    "management.jms.include-details=true",
    "management.endpoint.jms.enabled=true",
    "spring.jms.listener.auto-startup=false"
})
class JmsActuatorTest {

    @Autowired
    private JmsListenerDiscoveryService discoveryService;

    @Autowired
    private JmsManagementService managementService;

    @Autowired
    private JmsActuatorEndpoint actuatorEndpoint;

    @Autowired
    private JmsHealthIndicator healthIndicator;

    @Autowired
    private JmsListenerEndpointRegistry endpointRegistry;

    private BrokerService broker;

    @BeforeEach
    void setUp() throws Exception {
        // Start embedded ActiveMQ broker
        broker = new BrokerService();
        broker.addConnector("tcp://localhost:61616");
        broker.setPersistent(false);
        broker.start();
        
        // Wait a bit for broker to start
        Thread.sleep(1000);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (broker != null) {
            broker.stop();
        }
    }

    @Test
    void testListenerDiscovery() {
        // Test that listeners are discovered
        Map<String, JmsListenerInfo> listeners = discoveryService.getAllListeners();
        
        assertNotNull(listeners);
        assertFalse(listeners.isEmpty());
        
        // Check for our test listeners
        assertTrue(listeners.containsKey("testListener"));
        
        JmsListenerInfo info = listeners.get("testListener");
        assertNotNull(info);
        assertEquals("test.queue", info.getDestination());
        assertEquals("testJmsListener", info.getBeanName());
        assertEquals("handleTestMessage", info.getMethodName());
    }

    @Test
    void testListenerManagement() throws Exception {
        // Test starting a listener
        CompletableFuture<Boolean> startResult = managementService.startListener("testListener");
        assertTrue(startResult.get());
        
        // Verify listener is running
        JmsListenerInfo info = managementService.getListener("testListener");
        assertNotNull(info);
        assertEquals(JmsListenerInfo.ListenerStatus.RUNNING, info.getStatus());
        
        // Test stopping a listener
        CompletableFuture<Boolean> stopResult = managementService.stopListener("testListener");
        assertTrue(stopResult.get());
        
        // Verify listener is stopped
        info = managementService.getListener("testListener");
        assertNotNull(info);
        assertEquals(JmsListenerInfo.ListenerStatus.STOPPED, info.getStatus());
        
        // Test restarting a listener
        CompletableFuture<Boolean> restartResult = managementService.restartListener("testListener");
        assertTrue(restartResult.get());
        
        // Verify listener is running again
        info = managementService.getListener("testListener");
        assertNotNull(info);
        assertEquals(JmsListenerInfo.ListenerStatus.RUNNING, info.getStatus());
    }

    @Test
    void testActuatorEndpoint() {
        // Test getting all listeners
        Map<String, Object> allListeners = actuatorEndpoint.getAllListeners();
        assertNotNull(allListeners);
        assertTrue(allListeners.containsKey("listeners"));
        assertTrue(allListeners.containsKey("total"));
        
        // Test getting specific listener
        JmsListenerInfo specificListener = actuatorEndpoint.getListener("testListener");
        assertNotNull(specificListener);
        assertEquals("test.queue", specificListener.getDestination());
        
        // Test starting listener via endpoint
        Map<String, Object> startResponse = actuatorEndpoint.startListeners("testListener");
        assertNotNull(startResponse);
        assertTrue(startResponse.containsKey("operation"));
        assertEquals("start", startResponse.get("operation"));
        
        // Test stopping listener via endpoint
        Map<String, Object> stopResponse = actuatorEndpoint.stopListeners("testListener");
        assertNotNull(stopResponse);
        assertTrue(stopResponse.containsKey("operation"));
        assertEquals("stop", stopResponse.get("operation"));
    }

    @Test
    void testHealthIndicator() {
        Health health = healthIndicator.health();
        assertNotNull(health);
        
        // Check health details
        Map<String, Object> details = health.getDetails();
        assertTrue(details.containsKey("total"));
        assertTrue(details.containsKey("running"));
        assertTrue(details.containsKey("stopped"));
        assertTrue(details.containsKey("error"));
        
        // Total should be greater than 0
        assertTrue((Integer) details.get("total") > 0);
    }

    @Test
    void testStartAllListeners() throws Exception {
        CompletableFuture<Map<String, Boolean>> future = managementService.startAllListeners();
        Map<String, Boolean> results = future.get();
        
        assertNotNull(results);
        assertFalse(results.isEmpty());
        
        // All listeners should start successfully
        for (Boolean result : results.values()) {
            assertTrue(result);
        }
    }

    @Test
    void testStopAllListeners() throws Exception {
        // First start all listeners
        managementService.startAllListeners().get();
        
        // Then stop all
        CompletableFuture<Map<String, Boolean>> future = managementService.stopAllListeners();
        Map<String, Boolean> results = future.get();
        
        assertNotNull(results);
        assertFalse(results.isEmpty());
        
        // All listeners should stop successfully
        for (Boolean result : results.values()) {
            assertTrue(result);
        }
    }

    @Configuration
    @EnableJms
    static class TestConfig {

        @Bean
        public ConnectionFactory connectionFactory() {
            ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory();
            factory.setBrokerURL("tcp://localhost:61616");
            return factory;
        }

        @Bean
        public DefaultJmsListenerContainerFactory jmsListenerContainerFactory() {
            DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
            factory.setConnectionFactory(connectionFactory());
            factory.setAutoStartup(false); // Don't auto-start for testing
            return factory;
        }

        @Bean
        public JmsTemplate jmsTemplate() {
            return new JmsTemplate(connectionFactory());
        }
    }

    @Component("testJmsListener")
    static class TestJmsListener {

        @JmsListener(id = "testListener", destination = "test.queue")
        public void handleTestMessage(String message) {
            System.out.println("Test listener received: " + message);
        }
    }
}