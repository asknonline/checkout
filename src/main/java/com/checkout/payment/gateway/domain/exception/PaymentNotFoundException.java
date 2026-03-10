package com.checkout.payment.gateway.domain.exception;

import java.util.UUID;

public class PaymentNotFoundException extends RuntimeException {

  private final UUID id;

  public PaymentNotFoundException(UUID id) {
    super("Payment not found: " + id);
    this.id = id;
  }

  public UUID getId() {
    return id;
  }
}
