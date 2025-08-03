package com.chaouki.jms.starter.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Information about a JMS listener
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JmsListenerInfo {
    
    private String id;
    private String destination;
    private String containerFactory;
    private ListenerStatus status;
    private String errorDetails;
    private LocalDateTime lastStarted;
    private LocalDateTime lastStopped;
    private long messagesProcessed;
    private String beanName;
    private String methodName;
    
    public enum ListenerStatus {
        RUNNING, STOPPED, ERROR, UNKNOWN
    }

    public JmsListenerInfo() {}

    public JmsListenerInfo(String id, String destination) {
        this.id = id;
        this.destination = destination;
        this.status = ListenerStatus.UNKNOWN;
        this.messagesProcessed = 0;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public String getContainerFactory() {
        return containerFactory;
    }

    public void setContainerFactory(String containerFactory) {
        this.containerFactory = containerFactory;
    }

    public ListenerStatus getStatus() {
        return status;
    }

    public void setStatus(ListenerStatus status) {
        this.status = status;
    }

    public String getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
    }

    public LocalDateTime getLastStarted() {
        return lastStarted;
    }

    public void setLastStarted(LocalDateTime lastStarted) {
        this.lastStarted = lastStarted;
    }

    public LocalDateTime getLastStopped() {
        return lastStopped;
    }

    public void setLastStopped(LocalDateTime lastStopped) {
        this.lastStopped = lastStopped;
    }

    public long getMessagesProcessed() {
        return messagesProcessed;
    }

    public void setMessagesProcessed(long messagesProcessed) {
        this.messagesProcessed = messagesProcessed;
    }

    public String getBeanName() {
        return beanName;
    }

    public void setBeanName(String beanName) {
        this.beanName = beanName;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }
    
    public void incrementMessagesProcessed() {
        this.messagesProcessed++;
    }
}