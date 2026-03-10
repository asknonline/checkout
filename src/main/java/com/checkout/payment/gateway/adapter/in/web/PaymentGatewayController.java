package com.checkout.payment.gateway.adapter.in.web;

import com.checkout.payment.gateway.adapter.in.web.dto.PostPaymentRequest;
import com.checkout.payment.gateway.domain.model.Payment;
import com.checkout.payment.gateway.domain.port.in.GetPaymentUseCase;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentCommand;
import com.checkout.payment.gateway.domain.port.in.ProcessPaymentUseCase;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payment")
public class PaymentGatewayController {

  private final ProcessPaymentUseCase processPaymentUseCase;
  private final GetPaymentUseCase getPaymentUseCase;

  public PaymentGatewayController(ProcessPaymentUseCase processPaymentUseCase,
      GetPaymentUseCase getPaymentUseCase) {
    this.processPaymentUseCase = processPaymentUseCase;
    this.getPaymentUseCase = getPaymentUseCase;
  }

  @PostMapping
  public ResponseEntity<PostPaymentResponse> processPayment(
      @RequestBody PostPaymentRequest request) {
    ProcessPaymentCommand command = new ProcessPaymentCommand(
        request.cardNumber(),
        request.expiryMonth(),
        request.expiryYear(),
        request.currency(),
        request.amount(),
        request.cvv());
    Payment payment = processPaymentUseCase.processPayment(command);
    return ResponseEntity.ok(toResponse(payment));
  }

  @GetMapping("/{id}")
  public ResponseEntity<PostPaymentResponse> getPayment(@PathVariable UUID id) {
    Payment payment = getPaymentUseCase.getPayment(id);
    return ResponseEntity.ok(toResponse(payment));
  }

  private PostPaymentResponse toResponse(Payment payment) {
    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(payment.getId());
    response.setStatus(payment.getStatus());
    response.setCardNumberLastFour(payment.getCardNumberLastFour());
    response.setExpiryMonth(payment.getExpiryMonth());
    response.setExpiryYear(payment.getExpiryYear());
    response.setCurrency(payment.getCurrency());
    response.setAmount(payment.getAmount());
    return response;
  }
}
