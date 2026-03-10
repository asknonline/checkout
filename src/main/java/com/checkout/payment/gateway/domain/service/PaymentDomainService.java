package com.checkout.payment.gateway.domain.service;

import com.checkout.payment.gateway.domain.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.domain.exception.PaymentValidationException;
import com.checkout.payment.gateway.domain.model.Payment;
import com.checkout.payment.gateway.domain.port.in.GetPaymentUseCase;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentCommand;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentUseCase;
import com.checkout.payment.gateway.domain.port.out.BankGateway;
import com.checkout.payment.gateway.domain.port.out.BankPaymentRequest;
import com.checkout.payment.gateway.domain.port.out.BankPaymentResult;
import com.checkout.payment.gateway.domain.port.out.PaymentRepository;
import com.checkout.payment.gateway.domain.validation.PaymentRequestValidator;
import com.checkout.payment.gateway.domain.validation.ValidationResult;
import com.checkout.payment.gateway.enums.PaymentStatus;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentDomainService implements ProcessPaymentUseCase, GetPaymentUseCase {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentDomainService.class);

  private final PaymentRepository paymentRepository;
  private final BankGateway bankGateway;
  private final PaymentRequestValidator validator;

  public PaymentDomainService(PaymentRepository paymentRepository, BankGateway bankGateway,
      PaymentRequestValidator validator) {
    this.paymentRepository = paymentRepository;
    this.bankGateway = bankGateway;
    this.validator = validator;
  }

  @Override
  public Payment processPayment(ProcessPaymentCommand command) {
    ValidationResult validationResult = validator.validate(command);
    if (validationResult.hasErrors()) {
      throw new PaymentValidationException(validationResult.errors());
    }

    // All Integer fields are guaranteed non-null by the validator — safe to unbox
    int expiryMonth = Objects.requireNonNull(command.expiryMonth());
    int expiryYear  = Objects.requireNonNull(command.expiryYear());
    int amount      = Objects.requireNonNull(command.amount());

    // CVV forwarded to bank and then discarded — never persisted
    BankPaymentRequest bankRequest = new BankPaymentRequest(
        command.cardNumber(),
        expiryMonth,
        expiryYear,
        command.currency(),
        amount,
        command.cvv());

    BankPaymentResult result = bankGateway.processPayment(bankRequest);

    PaymentStatus status = (result instanceof BankPaymentResult.Authorized)
        ? PaymentStatus.AUTHORIZED
        : PaymentStatus.DECLINED;

    String lastFour = command.cardNumber()
        .substring(command.cardNumber().length() - 4);

    Payment payment = new Payment(
        UUID.randomUUID(),
        status,
        lastFour,
        expiryMonth,
        expiryYear,
        command.currency(),
        amount);

    paymentRepository.save(payment);
    LOG.info("Payment processed: id={}, status={}", payment.getId(), payment.getStatus());
    return payment;
  }

  @Override
  public Payment getPayment(UUID id) {
    return paymentRepository.findById(id)
        .orElseThrow(() -> new PaymentNotFoundException(id));
  }
}
