package com.commerce.backend.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

import com.cloudinary.Cloudinary;

@Configuration
public class CloudinaryConfig {

    @Value("${app.cloudinary.cloud-name}")
    private String cloudName;

    @Value("${app.cloudinary.api-key}")
    private String apiKey;

    @Value("${app.cloudinary.api-secret}")
    private String apiSecret;

    @Bean
    public Cloudinary cloudinary() {

        Assert.hasText(cloudName, "Cloudinary cloud name is missing.");
        Assert.hasText(apiKey, "Cloudinary API key is missing.");
        Assert.hasText(apiSecret, "Cloudinary API secret is missing.");

        Map<String, Object> configuration = new HashMap<>();

        configuration.put("cloud_name", cloudName);
        configuration.put("api_key", apiKey);
        configuration.put("api_secret", apiSecret);
        configuration.put("secure", true);

        return new Cloudinary(configuration);
    }
}