package com.commerce.backend.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment.mtn")
public class MtnMomoProperties {

    private String baseUrl;
    private String targetEnvironment;
    private String collectionSubscriptionKey;
    private String apiUser;
    private String apiKey;
    private String callbackUrl;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getTargetEnvironment() {
        return targetEnvironment;
    }

    public void setTargetEnvironment(String targetEnvironment) {
        this.targetEnvironment = targetEnvironment;
    }

    public String getCollectionSubscriptionKey() {
        return collectionSubscriptionKey;
    }

    public void setCollectionSubscriptionKey(String collectionSubscriptionKey) {
        this.collectionSubscriptionKey = collectionSubscriptionKey;
    }

    public String getApiUser() {
        return apiUser;
    }

    public void setApiUser(String apiUser) {
        this.apiUser = apiUser;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getCallbackUrl() {
        return callbackUrl;
    }

    public void setCallbackUrl(String callbackUrl) {
        this.callbackUrl = callbackUrl;
    }
}