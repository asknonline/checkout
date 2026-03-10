package com.checkout.payment.gateway.domain.port.out;

public interface BankGateway {

  /**
   * Forwards a payment to the acquiring bank.
   *
   * @throws com.checkout.payment.gateway.domain.exception.BankUnavailableException if the bank
   *     cannot be reached or returns an error.
   */
  BankPaymentResult processPayment(BankPaymentRequest request);
}
