package com.checkout.payment.gateway.adapter.out.bank.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record BankPaymentResponseDto(
    boolean authorized,
    @JsonProperty("authorization_code") String authorizationCode) {}
