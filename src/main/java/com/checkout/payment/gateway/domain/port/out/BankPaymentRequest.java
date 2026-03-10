package com.checkout.payment.gateway.domain.port.out;

public record BankPaymentRequest(
    String cardNumber,
    int expiryMonth,
    int expiryYear,
    String currency,
    int amount,
    String cvv) {}
