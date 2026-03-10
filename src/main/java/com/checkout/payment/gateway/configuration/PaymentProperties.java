package com.checkout.payment.gateway.configuration;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed configuration for payment-domain business rules.
 * Supported currencies can be changed per-environment without recompiling.
 * Prefix: {@code payment.*}
 */
@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(List<String> supportedCurrencies) {}
