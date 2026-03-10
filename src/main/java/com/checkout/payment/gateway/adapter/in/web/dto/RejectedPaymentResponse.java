package com.checkout.payment.gateway.adapter.in.web.dto;

import java.util.List;

public record RejectedPaymentResponse(String status, List<ValidationErrorDto> errors) {}
