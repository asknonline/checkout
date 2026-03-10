package com.checkout.payment.gateway.domain.exception;

import com.checkout.payment.gateway.domain.validation.ValidationError;
import java.util.List;

public class PaymentValidationException extends RuntimeException {

  private final List<ValidationError> errors;

  public PaymentValidationException(List<ValidationError> errors) {
    super("Payment validation failed");
    this.errors = List.copyOf(errors);
  }

  public List<ValidationError> getErrors() {
    return errors;
  }
}
