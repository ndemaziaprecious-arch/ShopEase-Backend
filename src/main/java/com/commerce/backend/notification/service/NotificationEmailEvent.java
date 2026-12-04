package com.commerce.backend.notification.service;
public record NotificationEmailEvent(String recipient, String subject, String message) { }
