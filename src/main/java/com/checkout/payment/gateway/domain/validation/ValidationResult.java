package com.checkout.payment.gateway.domain.validation;

import java.util.List;

public record ValidationResult(List<ValidationError> errors) {

  public ValidationResult {
    errors = List.copyOf(errors);
  }

  public boolean hasErrors() {
    return !errors.isEmpty();
  }
}
