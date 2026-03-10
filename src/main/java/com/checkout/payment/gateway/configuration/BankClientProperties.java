package com.checkout.payment.gateway.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed configuration for the acquiring bank HTTP client.
 * Extend here when adding API keys, retry counts, or circuit-breaker thresholds.
 * Prefix: {@code bank.*}
 */
@ConfigurationProperties(prefix = "bank")
public record BankClientProperties(String simulatorUrl) {}
