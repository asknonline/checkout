package com.checkout.payment.gateway.domain.exception;

public class BankUnavailableException extends RuntimeException {

  public BankUnavailableException(String message) {
    super(message);
  }
}
