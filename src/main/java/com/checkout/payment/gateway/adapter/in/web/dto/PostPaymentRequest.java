package com.checkout.payment.gateway.adapter.in.web.dto;

public record PostPaymentRequest(
    String cardNumber,
    Integer expiryMonth,
    Integer expiryYear,
    String currency,
    Integer amount,
    String cvv) {}
