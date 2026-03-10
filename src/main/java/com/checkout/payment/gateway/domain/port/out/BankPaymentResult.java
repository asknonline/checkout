package com.checkout.payment.gateway.domain.port.out;

public sealed interface BankPaymentResult permits BankPaymentResult.Authorized, BankPaymentResult.Declined {

  record Authorized(String authorizationCode) implements BankPaymentResult {}

  record Declined() implements BankPaymentResult {}
}
