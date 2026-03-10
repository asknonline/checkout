package com.checkout.payment.gateway.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.domain.exception.BankUnavailableException;
import com.checkout.payment.gateway.domain.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.domain.exception.PaymentValidationException;
import com.checkout.payment.gateway.domain.model.Payment;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentCommand;
import com.checkout.payment.gateway.domain.port.out.BankGateway;
import com.checkout.payment.gateway.domain.port.out.BankPaymentResult;
import com.checkout.payment.gateway.domain.port.out.PaymentRepository;
import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.domain.validation.PaymentRequestValidator;
import com.checkout.payment.gateway.enums.PaymentStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentDomainServiceTest {

  @Mock
  private PaymentRepository paymentRepository;

  @Mock
  private BankGateway bankGateway;

  private PaymentDomainService service;

  @BeforeEach
  void setUp() {
    // Real validator — keeps validation logic coupled to one source of truth
    service = new PaymentDomainService(paymentRepository, bankGateway,
        new PaymentRequestValidator(new PaymentProperties(List.of("GBP", "USD", "EUR"))));
  }

  // ── processPayment ────────────────────────────────────────────────────────────

  @Test
  void shouldReturnAuthorizedPaymentAndPersistIt() {
    when(bankGateway.processPayment(any())).thenReturn(new BankPaymentResult.Authorized("auth-001"));

    Payment result = service.processPayment(validCommand());

    assertThat(result.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    assertThat(result.getId()).isNotNull();
    assertThat(result.getCardNumberLastFour()).isEqualTo("8877");
    assertThat(result.getCurrency()).isEqualTo("GBP");
    assertThat(result.getAmount()).isEqualTo(100);
    verify(paymentRepository).save(result);
  }

  @Test
  void shouldReturnDeclinedPaymentAndPersistIt() {
    when(bankGateway.processPayment(any())).thenReturn(new BankPaymentResult.Declined());

    Payment result = service.processPayment(validCommand());

    assertThat(result.getStatus()).isEqualTo(PaymentStatus.DECLINED);
    verify(paymentRepository).save(result);
  }

  @Test
  void shouldStoreLastFourDigitsOfCardNumber() {
    when(bankGateway.processPayment(any())).thenReturn(new BankPaymentResult.Authorized("auth-002"));

    Payment result = service.processPayment(validCommand()); // card ends in "8877"

    assertThat(result.getCardNumberLastFour()).isEqualTo("8877");
  }

  @Test
  void shouldNeverStoreCvvInPayment() {
    when(bankGateway.processPayment(any())).thenReturn(new BankPaymentResult.Authorized("auth-003"));

    Payment result = service.processPayment(validCommand());

    // CVV is not a field on Payment — structural guarantee
    // Also verify it doesn't leak into toString()
    assertThat(result.toString()).doesNotContain("123");
  }

  @Test
  void shouldThrowValidationExceptionAndNotCallBankForInvalidRequest() {
    ProcessPaymentCommand invalid = new ProcessPaymentCommand(
        null, null, null, null, null, null);

    assertThatThrownBy(() -> service.processPayment(invalid))
        .isInstanceOf(PaymentValidationException.class)
        .satisfies(e -> {
          PaymentValidationException ex = (PaymentValidationException) e;
          assertThat(ex.getErrors()).isNotEmpty();
        });

    verify(bankGateway, never()).processPayment(any());
    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldNotPersistPaymentWhenBankIsUnavailable() {
    when(bankGateway.processPayment(any()))
        .thenThrow(new BankUnavailableException("Bank is down"));

    assertThatThrownBy(() -> service.processPayment(validCommand()))
        .isInstanceOf(BankUnavailableException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldForwardCardNumberToBankNotLastFour() {
    when(bankGateway.processPayment(any())).thenReturn(new BankPaymentResult.Authorized("auth-004"));

    service.processPayment(validCommand());

    verify(bankGateway).processPayment(
        argThat(req -> req.cardNumber().equals("2222405343248877")));
  }

  // ── getPayment ────────────────────────────────────────────────────────────────

  @Test
  void shouldReturnPaymentWhenItExists() {
    UUID id = UUID.randomUUID();
    Payment stored = new Payment(id, PaymentStatus.AUTHORIZED, "8877", 12,
        LocalDate.now().getYear() + 1, "GBP", 100);
    when(paymentRepository.findById(id)).thenReturn(Optional.of(stored));

    Payment result = service.getPayment(id);

    assertThat(result).isSameAs(stored);
  }

  @Test
  void shouldThrowPaymentNotFoundExceptionForUnknownId() {
    UUID id = UUID.randomUUID();
    when(paymentRepository.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getPayment(id))
        .isInstanceOf(PaymentNotFoundException.class)
        .satisfies(e -> assertThat(((PaymentNotFoundException) e).getId()).isEqualTo(id));
  }

  // ── Helpers ───────────────────────────────────────────────────────────────────

  private ProcessPaymentCommand validCommand() {
    return new ProcessPaymentCommand(
        "2222405343248877",
        12,
        LocalDate.now().getYear() + 1,
        "GBP",
        100,
        "123");
  }

  // Mockito argThat helper
  private static <T> T argThat(org.mockito.ArgumentMatcher<T> matcher) {
    return org.mockito.ArgumentMatchers.argThat(matcher);
  }
}
