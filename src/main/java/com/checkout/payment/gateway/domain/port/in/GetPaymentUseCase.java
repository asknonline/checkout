package com.checkout.payment.gateway.domain.port.in;

import com.checkout.payment.gateway.domain.model.Payment;
import java.util.UUID;

public interface GetPaymentUseCase {

  /**
   * Retrieves a previously processed payment.
   *
   * @throws com.checkout.payment.gateway.domain.exception.PaymentNotFoundException if no payment
   *     exists for the given id.
   */
  Payment getPayment(UUID id);
}
