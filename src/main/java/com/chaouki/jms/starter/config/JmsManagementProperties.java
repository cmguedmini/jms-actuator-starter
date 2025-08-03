package com.chaouki.jms.starter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for JMS management
 */
@ConfigurationProperties(prefix = "management.jms")
public class JmsManagementProperties {
    
    /**
     * Enable JMS management endpoints
     */
    private boolean enabled = true;
    
    /**
     * Auto-discover JMS listeners
     */
    private boolean autoDiscover = true;
    
    /**
     * Include listener details in health check
     */
    private boolean includeDetails = true;
    
    /**
     * Timeout for listener operations (in milliseconds)
     */
    private long operationTimeout = 5000;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAutoDiscover() {
        return autoDiscover;
    }

    public void setAutoDiscover(boolean autoDiscover) {
        this.autoDiscover = autoDiscover;
    }

    public boolean isIncludeDetails() {
        return includeDetails;
    }

    public void setIncludeDetails(boolean includeDetails) {
        this.includeDetails = includeDetails;
    }

    public long getOperationTimeout() {
        return operationTimeout;
    }

    public void setOperationTimeout(long operationTimeout) {
        this.operationTimeout = operationTimeout;
    }
}