package com.checkout.payment.gateway.adapter.in.web.dto;

public record ValidationErrorDto(String field, String code, String message) {}
