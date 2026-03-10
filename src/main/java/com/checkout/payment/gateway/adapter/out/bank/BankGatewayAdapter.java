package com.checkout.payment.gateway.adapter.out.bank;

import com.checkout.payment.gateway.adapter.out.bank.dto.BankPaymentRequestDto;
import com.checkout.payment.gateway.adapter.out.bank.dto.BankPaymentResponseDto;
import com.checkout.payment.gateway.configuration.BankClientProperties;
import com.checkout.payment.gateway.domain.exception.BankUnavailableException;
import com.checkout.payment.gateway.domain.port.out.BankGateway;
import com.checkout.payment.gateway.domain.port.out.BankPaymentRequest;
import com.checkout.payment.gateway.domain.port.out.BankPaymentResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
public class BankGatewayAdapter implements BankGateway {

  private static final Logger LOG = LoggerFactory.getLogger(BankGatewayAdapter.class);

  private final RestTemplate restTemplate;
  private final BankClientProperties bankProperties;

  public BankGatewayAdapter(RestTemplate restTemplate, BankClientProperties bankProperties) {
    this.restTemplate = restTemplate;
    this.bankProperties = bankProperties;
  }

  @Override
  public BankPaymentResult processPayment(BankPaymentRequest request) {
    BankPaymentRequestDto dto = new BankPaymentRequestDto(
        request.cardNumber(),
        formatExpiryDate(request.expiryMonth(), request.expiryYear()),
        request.currency(),
        request.amount(),
        request.cvv());

    try {
      ResponseEntity<BankPaymentResponseDto> response = restTemplate.postForEntity(
          bankProperties.simulatorUrl() + "/payments", dto, BankPaymentResponseDto.class);

      BankPaymentResponseDto body = response.getBody();
      if (body == null) {
        throw new BankUnavailableException("Empty response from bank");
      }

      return body.authorized()
          ? new BankPaymentResult.Authorized(body.authorizationCode())
          : new BankPaymentResult.Declined();

    } catch (HttpClientErrorException | HttpServerErrorException e) {
      LOG.error("Bank returned error status {}: {}", e.getStatusCode(), e.getMessage());
      throw new BankUnavailableException("Bank returned error: " + e.getStatusCode());
    } catch (ResourceAccessException e) {
      LOG.error("Cannot reach bank: {}", e.getMessage());
      throw new BankUnavailableException("Cannot reach bank");
    }
  }

  private String formatExpiryDate(int month, int year) {
    return String.format("%02d/%d", month, year);
  }
}
