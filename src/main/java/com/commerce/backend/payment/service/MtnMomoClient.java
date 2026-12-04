package com.commerce.backend.payment.service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.commerce.backend.payment.config.MtnMomoProperties;

@Component
public class MtnMomoClient {

    private final MtnMomoProperties properties;
    private final RestClient restClient;

    public MtnMomoClient(MtnMomoProperties properties) {
        this.properties = properties;

        String baseUrl = properties.getBaseUrl();

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));

        RestClient.Builder builder = RestClient.builder()
                .requestFactory(requestFactory);

        if (baseUrl != null && !baseUrl.isBlank()) {
            builder.baseUrl(baseUrl.trim().replaceAll("/+$", ""));
        }

        this.restClient = builder.build();
    }

    public void requireConfigured() {
        if (properties.getBaseUrl() == null
                || properties.getBaseUrl().isBlank()) {

            throw new IllegalStateException(
                    "MTN MoMo base URL is not configured."
            );
        }

        if (properties.getCollectionSubscriptionKey() == null
                || properties.getCollectionSubscriptionKey().isBlank()) {

            throw new IllegalStateException(
                    "MTN Collection subscription key is not configured."
            );
        }

        if (properties.getTargetEnvironment() == null
                || properties.getTargetEnvironment().isBlank()) {

            throw new IllegalStateException(
                    "MTN target environment is not configured."
            );
        }
    }

    public String generateRequestId() {
        return UUID.randomUUID().toString();
    }

    public HttpHeaders createHeaders(String accessToken) {
        requireConfigured();

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException(
                    "MTN access token is required."
            );
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken.trim());
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("User-Agent", "ShopEase-Backend/1.0");
        headers.set(
                "X-Target-Environment",
                properties.getTargetEnvironment().trim()
        );
        headers.set(
                "Ocp-Apim-Subscription-Key",
                properties.getCollectionSubscriptionKey().trim()
        );

        String callbackUrl = properties.getCallbackUrl();
        if (callbackUrl != null && !callbackUrl.isBlank()) {
            headers.set("X-Callback-Url", callbackUrl.trim());
        }

        return headers;
    }

    public MtnMomoProperties getProperties() {
        return properties;
    }

    public RestClient getRestClient() {
        return restClient;
    }
}