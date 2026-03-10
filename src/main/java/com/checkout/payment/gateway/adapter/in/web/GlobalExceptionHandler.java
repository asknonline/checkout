package com.checkout.payment.gateway.adapter.in.web;

import com.checkout.payment.gateway.adapter.in.web.dto.RejectedPaymentResponse;
import com.checkout.payment.gateway.adapter.in.web.dto.ValidationErrorDto;
import com.checkout.payment.gateway.domain.exception.BankUnavailableException;
import com.checkout.payment.gateway.domain.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.domain.exception.PaymentValidationException;
import com.checkout.payment.gateway.model.ErrorResponse;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(PaymentValidationException.class)
  @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
  public RejectedPaymentResponse handleValidationException(PaymentValidationException ex) {
    List<ValidationErrorDto> errorDtos = ex.getErrors().stream()
        .map(e -> new ValidationErrorDto(e.field(), e.code(), e.message()))
        .toList();
    return new RejectedPaymentResponse("Rejected", errorDtos);
  }

  @ExceptionHandler(PaymentNotFoundException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public ErrorResponse handleNotFound(PaymentNotFoundException ex) {
    return new ErrorResponse("Payment not found: " + ex.getId());
  }

  @ExceptionHandler(BankUnavailableException.class)
  @ResponseStatus(HttpStatus.BAD_GATEWAY)
  public ErrorResponse handleBankUnavailable(BankUnavailableException ex) {
    LOG.error("Bank unavailable: {}", ex.getMessage());
    return new ErrorResponse("Bank service unavailable");
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public ErrorResponse handleUnexpected(Exception ex) {
    LOG.error("Unexpected error", ex);
    return new ErrorResponse("Internal server error");
  }
}
