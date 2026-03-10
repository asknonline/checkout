package com.checkout.payment.gateway.domain.validation;

public record ValidationError(String field, String code, String message) {}
