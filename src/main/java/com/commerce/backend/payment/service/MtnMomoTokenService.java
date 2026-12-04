package com.commerce.backend.payment.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import com.commerce.backend.payment.config.MtnMomoProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class MtnMomoTokenService {

    private static final long EXPIRY_BUFFER_SECONDS = 60;
    private static final int BODY_PREVIEW_MAX_LENGTH = 240;

    private final MtnMomoClient client;
    private final MtnMomoProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private volatile String cachedAccessToken;
    private volatile Instant tokenExpiresAt;

    public MtnMomoTokenService(
            MtnMomoClient client,
            MtnMomoProperties properties) {

        this.client = client;
        this.properties = properties;
    }

    public String generateAccessToken() {
        if (isTokenValid()) {
            return cachedAccessToken;
        }

        synchronized (this) {
            if (isTokenValid()) {
                return cachedAccessToken;
            }

            clearCachedToken();
            return requestNewAccessToken();
        }
    }

    private String requestNewAccessToken() {
        validateCredentials();
        client.requireConfigured();

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("User-Agent", "ShopEase-Backend/1.0");
        headers.set("Content-Length", "0");
        headers.setBasicAuth(
                properties.getApiUser().trim(),
                properties.getApiKey().trim()
        );
        headers.set(
                "Ocp-Apim-Subscription-Key",
                properties.getCollectionSubscriptionKey().trim()
        );
        headers.set(
                "X-Target-Environment",
                properties.getTargetEnvironment().trim()
        );

        try {
            TokenHttpResponse response = client.getRestClient()
                    .post()
                    .uri("/collection/token/")
                    .headers(h -> h.addAll(headers))
                    .exchange((request, serverResponse) -> {
                        byte[] responseBytes =
                                serverResponse.getBody().readAllBytes();

                        String responseBody = new String(
                                responseBytes,
                                StandardCharsets.UTF_8
                        );

                        String contentType = serverResponse
                                .getHeaders()
                                .getFirst(HttpHeaders.CONTENT_TYPE);

                        return new TokenHttpResponse(
                                serverResponse.getStatusCode().value(),
                                contentType,
                                responseBody
                        );
                    });

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "MTN token request failed. HTTP status: "
                                + response.statusCode()
                                + ", Body preview: "
                                + bodyPreview(response.body())
                );
            }

            if (response.body() == null
                    || response.body().isBlank()) {

                throw new IllegalStateException(
                        "MTN returned an empty token response."
                );
            }

            if (response.contentType() == null
                    || !response.contentType().toLowerCase()
                            .contains("application/json")) {

                throw new IllegalStateException(
                        "MTN returned a non-JSON token response. "
                                + "HTTP status: "
                                + response.statusCode()
                                + ", Content-Type: "
                                + response.contentType()
                                + ", Body preview: "
                                + bodyPreview(response.body())
                );
            }

            Map<String, Object> tokenResponse = objectMapper.readValue(
                    response.body(),
                    new TypeReference<>() {
                    }
            );
        

            Object accessTokenValue = tokenResponse.get("access_token");
            Object expiresInValue = tokenResponse.get("expires_in");

            if (accessTokenValue == null || expiresInValue == null) {
                throw new IllegalStateException(
                        "MTN returned an invalid access-token response."
                );
            }

            String accessToken = accessTokenValue.toString();

            if (!(expiresInValue instanceof Number)) {
                throw new IllegalStateException(
                        "MTN returned an invalid token expiration value."
                );
            }

            long expiresIn = ((Number) expiresInValue).longValue();

            if (accessToken.isBlank()
                    || expiresIn <= EXPIRY_BUFFER_SECONDS) {

                throw new IllegalStateException(
                        "MTN returned an unusable access token."
                );
            }

            cachedAccessToken = accessToken;
            tokenExpiresAt = Instant.now().plusSeconds(
                    expiresIn - EXPIRY_BUFFER_SECONDS
            );

            return cachedAccessToken;

        } catch (IllegalStateException exception) {
            clearCachedToken();
            throw exception;

        } catch (Exception exception) {
            clearCachedToken();
            throw new IllegalStateException(
                    "Could not process MTN token response: "
                            + exception.getClass().getSimpleName(),
                    exception
            );
        }
    }

    private void validateCredentials() {
        if (isBlank(properties.getApiUser())
                || isBlank(properties.getApiKey())
                || isBlank(properties.getCollectionSubscriptionKey())
                || isBlank(properties.getTargetEnvironment())) {

            throw new IllegalStateException(
                    "MTN authentication configuration is incomplete."
            );
        }
    }

    private boolean isTokenValid() {
        return cachedAccessToken != null
                && tokenExpiresAt != null
                && Instant.now().isBefore(tokenExpiresAt);
    }

    private void clearCachedToken() {
        cachedAccessToken = null;
        tokenExpiresAt = null;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String bodyPreview(String body) {
        if (body == null || body.isBlank()) {
            return "<empty>";
        }

        String singleLine = body.replaceAll("\\s+", " ").trim();

        if (singleLine.length() <= BODY_PREVIEW_MAX_LENGTH) {
            return singleLine;
        }

        return singleLine.substring(0, BODY_PREVIEW_MAX_LENGTH) + "...";
    }

    private record TokenHttpResponse(
            int statusCode,
            String contentType,
            String body) {
    }
}