package com.checkout.payment.gateway.domain.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentCommand;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PaymentRequestValidatorTest {

  private PaymentRequestValidator validator;

  // A fully valid command — override individual fields per test
  private static final String VALID_CARD = "2222405343248877"; // 16-digit numeric
  private static final int VALID_MONTH = 12;
  private static final int VALID_YEAR = LocalDate.now().getYear() + 1;
  private static final String VALID_CURRENCY = "GBP";
  private static final int VALID_AMOUNT = 100;
  private static final String VALID_CVV = "123";

  @BeforeEach
  void setUp() {
    validator = new PaymentRequestValidator(new PaymentProperties(List.of("GBP", "USD", "EUR")));
  }

  // ── Card number ─────────────────────────────────────────────────────────────

  @Test
  void shouldRejectNullCardNumber() {
    var result = validate(null, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "cardNumber", "CARD_NUMBER_REQUIRED");
  }

  @Test
  void shouldRejectBlankCardNumber() {
    var result = validate("   ", VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "cardNumber", "CARD_NUMBER_REQUIRED");
  }

  @Test
  void shouldRejectNonNumericCardNumber() {
    var result = validate("1234abcd5678", VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "cardNumber", "CARD_NUMBER_NOT_NUMERIC");
  }

  @Test
  void shouldRejectCardNumberTooShort() {
    var result = validate("1234567890123", VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV); // 13 digits
    assertHasError(result, "cardNumber", "CARD_NUMBER_INVALID_LENGTH");
  }

  @Test
  void shouldRejectCardNumberTooLong() {
    var result = validate("12345678901234567890", VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV); // 20 digits
    assertHasError(result, "cardNumber", "CARD_NUMBER_INVALID_LENGTH");
  }

  @Test
  void shouldAcceptCardNumber14Digits() {
    var result = validate("12345678901234", VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "cardNumber");
  }

  @Test
  void shouldAcceptCardNumber19Digits() {
    var result = validate("1234567890123456789", VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "cardNumber");
  }

  // ── Expiry month ─────────────────────────────────────────────────────────────

  @Test
  void shouldRejectNullExpiryMonth() {
    var result = validate(VALID_CARD, null, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "expiryMonth", "EXPIRY_MONTH_REQUIRED");
  }

  @Test
  void shouldRejectExpiryMonthZero() {
    var result = validate(VALID_CARD, 0, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "expiryMonth", "EXPIRY_MONTH_INVALID");
  }

  @Test
  void shouldRejectExpiryMonthThirteen() {
    var result = validate(VALID_CARD, 13, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "expiryMonth", "EXPIRY_MONTH_INVALID");
  }

  @Test
  void shouldAcceptExpiryMonthOne() {
    var result = validate(VALID_CARD, 1, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "expiryMonth");
  }

  @Test
  void shouldAcceptExpiryMonthTwelve() {
    var result = validate(VALID_CARD, 12, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "expiryMonth");
  }

  // ── Expiry year / combined date ───────────────────────────────────────────

  @Test
  void shouldRejectNullExpiryYear() {
    var result = validate(VALID_CARD, VALID_MONTH, null, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "expiryYear", "EXPIRY_YEAR_REQUIRED");
  }

  @Test
  void shouldRejectExpiredCard() {
    int pastYear = LocalDate.now().getYear() - 1;
    var result = validate(VALID_CARD, 1, pastYear, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "expiryDate", "EXPIRY_DATE_IN_PAST");
  }

  @Test
  void shouldRejectCardExpiringLastMonth() {
    LocalDate now = LocalDate.now();
    // Card expired last month
    LocalDate lastMonth = now.minusMonths(1);
    var result = validate(VALID_CARD, lastMonth.getMonthValue(), lastMonth.getYear(),
        VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "expiryDate", "EXPIRY_DATE_IN_PAST");
  }

  @Test
  void shouldAcceptCardExpiringThisMonth() {
    // A card expiring this month is still valid through the end of the month
    LocalDate now = LocalDate.now();
    var result = validate(VALID_CARD, now.getMonthValue(), now.getYear(),
        VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "expiryDate");
  }

  @Test
  void shouldAcceptCardExpiringNextYear() {
    var result = validate(VALID_CARD, 1, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "expiryDate");
  }

  // ── Currency ─────────────────────────────────────────────────────────────────

  @Test
  void shouldRejectNullCurrency() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, null, VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "currency", "CURRENCY_REQUIRED");
  }

  @Test
  void shouldRejectNonThreeCharCurrency() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, "GB", VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "currency", "CURRENCY_INVALID_LENGTH");
  }

  @Test
  void shouldRejectUnsupportedCurrency() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, "JPY", VALID_AMOUNT, VALID_CVV);
    assertHasError(result, "currency", "CURRENCY_NOT_SUPPORTED");
  }

  @Test
  void shouldAcceptGbp() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, "GBP", VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "currency");
  }

  @Test
  void shouldAcceptUsd() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, "USD", VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "currency");
  }

  @Test
  void shouldAcceptEur() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, "EUR", VALID_AMOUNT, VALID_CVV);
    assertNoErrorOnField(result, "currency");
  }

  // ── Amount ────────────────────────────────────────────────────────────────────

  @Test
  void shouldRejectNullAmount() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, null, VALID_CVV);
    assertHasError(result, "amount", "AMOUNT_REQUIRED");
  }

  @Test
  void shouldRejectZeroAmount() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, 0, VALID_CVV);
    assertHasError(result, "amount", "AMOUNT_MUST_BE_POSITIVE");
  }

  @Test
  void shouldRejectNegativeAmount() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, -1, VALID_CVV);
    assertHasError(result, "amount", "AMOUNT_MUST_BE_POSITIVE");
  }

  @Test
  void shouldAcceptPositiveAmount() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, 1, VALID_CVV);
    assertNoErrorOnField(result, "amount");
  }

  // ── CVV ───────────────────────────────────────────────────────────────────────

  @Test
  void shouldRejectNullCvv() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, null);
    assertHasError(result, "cvv", "CVV_REQUIRED");
  }

  @Test
  void shouldRejectNonNumericCvv() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, "12a");
    assertHasError(result, "cvv", "CVV_NOT_NUMERIC");
  }

  @Test
  void shouldRejectCvvTooShort() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, "12");
    assertHasError(result, "cvv", "CVV_INVALID_LENGTH");
  }

  @Test
  void shouldRejectCvvTooLong() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, "12345");
    assertHasError(result, "cvv", "CVV_INVALID_LENGTH");
  }

  @Test
  void shouldAcceptThreeDigitCvv() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, "123");
    assertNoErrorOnField(result, "cvv");
  }

  @Test
  void shouldAcceptFourDigitCvv() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, "1234");
    assertNoErrorOnField(result, "cvv");
  }

  // ── Notification pattern — collect all errors ─────────────────────────────

  @Test
  void shouldCollectAllErrorsAcrossAllFields() {
    var result = validate(null, null, null, null, null, null);
    assertThat(result.hasErrors()).isTrue();
    assertThat(result.errors()).hasSizeGreaterThanOrEqualTo(6); // one per field
  }

  @Test
  void shouldPassForFullyValidCommand() {
    var result = validate(VALID_CARD, VALID_MONTH, VALID_YEAR, VALID_CURRENCY, VALID_AMOUNT, VALID_CVV);
    assertThat(result.hasErrors()).isFalse();
  }

  // ── Helpers ───────────────────────────────────────────────────────────────────

  private ValidationResult validate(String cardNumber, Integer expiryMonth, Integer expiryYear,
      String currency, Integer amount, String cvv) {
    return validator.validate(
        new ProcessPaymentCommand(cardNumber, expiryMonth, expiryYear, currency, amount, cvv));
  }

  private void assertHasError(ValidationResult result, String field, String code) {
    assertThat(result.hasErrors()).isTrue();
    assertThat(result.errors())
        .anyMatch(e -> e.field().equals(field) && e.code().equals(code));
  }

  private void assertNoErrorOnField(ValidationResult result, String field) {
    assertThat(result.errors())
        .noneMatch(e -> e.field().equals(field));
  }
}
