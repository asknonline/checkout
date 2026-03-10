package com.checkout.payment.gateway.domain.validation;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentCommand;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class PaymentRequestValidator {

  private final List<ValidationRule> rules;

  public PaymentRequestValidator(PaymentProperties paymentProperties) {
    Set<String> supported = Set.copyOf(paymentProperties.supportedCurrencies());
    String label = paymentProperties.supportedCurrencies().stream()
        .sorted().collect(Collectors.joining(", "));

    this.rules = List.of(
        cardNumberRequired(),
        cardNumberNumeric(),
        cardNumberLength(),
        expiryMonthRequired(),
        expiryMonthRange(),
        expiryYearRequired(),
        expiryNotExpired(),
        currencyRequired(),
        currencyLength(),
        currencySupported(supported, label),
        amountRequired(),
        amountPositive(),
        cvvRequired(),
        cvvNumeric(),
        cvvLength()
    );
  }

  public ValidationResult validate(ProcessPaymentCommand cmd) {
    return new ValidationResult(
        rules.stream()
            .map(rule -> rule.validate(cmd))
            .flatMap(Optional::stream)
            .toList());
  }

  // ── Card number ──────────────────────────────────────────────────────────────

  private static ValidationRule cardNumberRequired() {
    return cmd -> (cmd.cardNumber() == null || cmd.cardNumber().isBlank())
        ? Optional.of(new ValidationError("cardNumber", "CARD_NUMBER_REQUIRED",
            "Card number is required"))
        : Optional.empty();
  }

  private static ValidationRule cardNumberNumeric() {
    return cmd -> (cmd.cardNumber() != null && !cmd.cardNumber().isBlank()
        && !cmd.cardNumber().matches("\\d+"))
        ? Optional.of(new ValidationError("cardNumber", "CARD_NUMBER_NOT_NUMERIC",
            "Card number must contain only numeric characters"))
        : Optional.empty();
  }

  private static ValidationRule cardNumberLength() {
    return cmd -> (cmd.cardNumber() != null && !cmd.cardNumber().isBlank()
        && (cmd.cardNumber().length() < 14 || cmd.cardNumber().length() > 19))
        ? Optional.of(new ValidationError("cardNumber", "CARD_NUMBER_INVALID_LENGTH",
            "Card number must be between 14 and 19 digits"))
        : Optional.empty();
  }

  // ── Expiry month ─────────────────────────────────────────────────────────────

  private static ValidationRule expiryMonthRequired() {
    return cmd -> cmd.expiryMonth() == null
        ? Optional.of(new ValidationError("expiryMonth", "EXPIRY_MONTH_REQUIRED",
            "Expiry month is required"))
        : Optional.empty();
  }

  private static ValidationRule expiryMonthRange() {
    return cmd -> (cmd.expiryMonth() != null
        && (cmd.expiryMonth() < 1 || cmd.expiryMonth() > 12))
        ? Optional.of(new ValidationError("expiryMonth", "EXPIRY_MONTH_INVALID",
            "Expiry month must be between 1 and 12"))
        : Optional.empty();
  }

  // ── Expiry year ───────────────────────────────────────────────────────────────

  private static ValidationRule expiryYearRequired() {
    return cmd -> cmd.expiryYear() == null
        ? Optional.of(new ValidationError("expiryYear", "EXPIRY_YEAR_REQUIRED",
            "Expiry year is required"))
        : Optional.empty();
  }

  private static ValidationRule expiryNotExpired() {
    return cmd -> {
      if (cmd.expiryYear() == null || cmd.expiryMonth() == null) return Optional.empty();
      if (cmd.expiryMonth() < 1 || cmd.expiryMonth() > 12) return Optional.empty();
      LocalDate now = LocalDate.now();
      boolean expired = cmd.expiryYear() < now.getYear()
          || (cmd.expiryYear() == now.getYear() && cmd.expiryMonth() < now.getMonthValue());
      return expired
          ? Optional.of(new ValidationError("expiryDate", "EXPIRY_DATE_IN_PAST",
              "Card expiry date must be in the future"))
          : Optional.empty();
    };
  }

  // ── Currency ─────────────────────────────────────────────────────────────────

  private static ValidationRule currencyRequired() {
    return cmd -> (cmd.currency() == null || cmd.currency().isBlank())
        ? Optional.of(new ValidationError("currency", "CURRENCY_REQUIRED",
            "Currency is required"))
        : Optional.empty();
  }

  private static ValidationRule currencyLength() {
    return cmd -> (cmd.currency() != null && !cmd.currency().isBlank()
        && cmd.currency().length() != 3)
        ? Optional.of(new ValidationError("currency", "CURRENCY_INVALID_LENGTH",
            "Currency must be 3 characters"))
        : Optional.empty();
  }

  private static ValidationRule currencySupported(Set<String> supported, String label) {
    return cmd -> (cmd.currency() != null && cmd.currency().length() == 3
        && !supported.contains(cmd.currency().toUpperCase()))
        ? Optional.of(new ValidationError("currency", "CURRENCY_NOT_SUPPORTED",
            "Currency must be one of: " + label))
        : Optional.empty();
  }

  // ── Amount ───────────────────────────────────────────────────────────────────

  private static ValidationRule amountRequired() {
    return cmd -> cmd.amount() == null
        ? Optional.of(new ValidationError("amount", "AMOUNT_REQUIRED",
            "Amount is required"))
        : Optional.empty();
  }

  private static ValidationRule amountPositive() {
    return cmd -> (cmd.amount() != null && cmd.amount() < 1)
        ? Optional.of(new ValidationError("amount", "AMOUNT_MUST_BE_POSITIVE",
            "Amount must be a positive integer"))
        : Optional.empty();
  }

  // ── CVV ───────────────────────────────────────────────────────────────────────

  private static ValidationRule cvvRequired() {
    return cmd -> (cmd.cvv() == null || cmd.cvv().isBlank())
        ? Optional.of(new ValidationError("cvv", "CVV_REQUIRED",
            "CVV is required"))
        : Optional.empty();
  }

  private static ValidationRule cvvNumeric() {
    return cmd -> (cmd.cvv() != null && !cmd.cvv().isBlank()
        && !cmd.cvv().matches("\\d+"))
        ? Optional.of(new ValidationError("cvv", "CVV_NOT_NUMERIC",
            "CVV must contain only numeric characters"))
        : Optional.empty();
  }

  private static ValidationRule cvvLength() {
    return cmd -> (cmd.cvv() != null && !cmd.cvv().isBlank()
        && (cmd.cvv().length() < 3 || cmd.cvv().length() > 4))
        ? Optional.of(new ValidationError("cvv", "CVV_INVALID_LENGTH",
            "CVV must be 3 or 4 digits"))
        : Optional.empty();
  }
}
