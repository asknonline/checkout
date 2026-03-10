package com.checkout.payment.gateway.domain.port.in;

public record ProcessPaymentCommand(
    String cardNumber,
    Integer expiryMonth,
    Integer expiryYear,
    String currency,
    Integer amount,
    String cvv) {}
