package com.checkout.payment.gateway.domain.port.in;

import com.checkout.payment.gateway.domain.model.Payment;

public interface ProcessPaymentUseCase {

  /**
   * Processes a payment request.
   *
   * @throws com.checkout.payment.gateway.domain.exception.PaymentValidationException if the
   *     request fails validation — payment is rejected without calling the bank.
   * @throws com.checkout.payment.gateway.domain.exception.BankUnavailableException if the
   *     acquiring bank cannot be reached.
   */
  Payment processPayment(ProcessPaymentCommand command);
}
