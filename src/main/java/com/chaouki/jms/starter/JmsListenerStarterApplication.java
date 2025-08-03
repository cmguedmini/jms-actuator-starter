package com.chaouki.jms.starter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * Test application for JMS Actuator Starter
 */
@SpringBootApplication
@EnableJms
public class JmsListenerStarterApplication {

    public static void main(String[] args) {
        SpringApplication.run(JmsListenerStarterApplication.class, args);
    }

    /**
     * Sample JMS listener for testing
     */
    @Component
    public static class SampleJmsListener {

        @JmsListener(id = "testListener1", destination = "test.queue.1")
        public void handleMessage1(String message) {
            System.out.println("Received message 1: " + message);
        }

        @JmsListener(id = "testListener2", destination = "test.queue.2", containerFactory = "jmsListenerContainerFactory")
        public void handleMessage2(String message) {
            System.out.println("Received message 2: " + message);
        }

        @JmsListener(destination = "test.queue.3")
        public void handleMessage3(String message) {
            System.out.println("Received message 3: " + message);
        }
    }
}
