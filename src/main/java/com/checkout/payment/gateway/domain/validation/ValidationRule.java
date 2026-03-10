package com.checkout.payment.gateway.domain.validation;

import com.checkout.payment.gateway.domain.port.in.ProcessPaymentCommand;
import java.util.Optional;

@FunctionalInterface
public interface ValidationRule {
  Optional<ValidationError> validate(ProcessPaymentCommand command);
}
