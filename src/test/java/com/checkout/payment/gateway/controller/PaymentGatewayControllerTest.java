package com.checkout.payment.gateway.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.domain.exception.BankUnavailableException;
import com.checkout.payment.gateway.domain.port.out.BankGateway;
import com.checkout.payment.gateway.domain.port.out.BankPaymentResult;
import java.util.UUID;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockBean
  private BankGateway bankGateway;

  // ── GET /payment/{id} ─────────────────────────────────────────────────────────

  @Test
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    when(bankGateway.processPayment(any()))
        .thenReturn(new BankPaymentResult.Authorized("auth-get-test"));

    MvcResult postResult = mvc.perform(post("/payment")
            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .content(validPaymentRequest("2222405343244321")))
        .andExpect(status().isOk())
        .andReturn();

    String id = com.jayway.jsonpath.JsonPath.read(postResult.getResponse().getContentAsString(), "$.id");

    mvc.perform(get("/payment/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("4321"))
        .andExpect(jsonPath("$.expiryMonth").value(4))
        .andExpect(jsonPath("$.expiryYear").value(2030))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  @Test
  void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
    mvc.perform(get("/payment/" + UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").exists());
  }

  // ── POST /payment — authorized ────────────────────────────────────────────────

  @Test
  void whenValidRequestThenAuthorizedResponseReturned() throws Exception {
    when(bankGateway.processPayment(any()))
        .thenReturn(new BankPaymentResult.Authorized("auth-abc-123"));

    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(validPaymentRequest("2222405343248877")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("8877"))
        .andExpect(jsonPath("$.expiryMonth").value(4))
        .andExpect(jsonPath("$.expiryYear").value(2030))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  @Test
  void whenValidRequestThenDeclinedResponseReturned() throws Exception {
    when(bankGateway.processPayment(any()))
        .thenReturn(new BankPaymentResult.Declined());

    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(validPaymentRequest("2222405343248112")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("Declined"));
  }

  // ── POST /payment — rejected (validation failures) ────────────────────────────

  @Test
  void whenCardNumberMissingThenRejectedWith422() throws Exception {
    String body = """
        {
          "expiryMonth": 4,
          "expiryYear": 2030,
          "currency": "GBP",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(post("/payment").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value("Rejected"))
        .andExpect(jsonPath("$.errors").isArray())
        .andExpect(jsonPath("$.errors[0].field").value("cardNumber"))
        .andExpect(jsonPath("$.errors[0].code").value("CARD_NUMBER_REQUIRED"));
  }

  @Test
  void whenAllFieldsMissingThenAllErrorsCollectedAndRejected() throws Exception {
    mvc.perform(post("/payment").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value("Rejected"))
        .andExpect(jsonPath("$.errors.length()").value(6));
  }

  @Test
  void whenCurrencyUnsupportedThenRejected() throws Exception {
    String body = """
        {
          "cardNumber": "2222405343248877",
          "expiryMonth": 4,
          "expiryYear": 2030,
          "currency": "JPY",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(post("/payment").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.errors[0].code").value("CURRENCY_NOT_SUPPORTED"));
  }

  @Test
  void whenCardNumberNonNumericThenRejected() throws Exception {
    String body = """
        {
          "cardNumber": "1234abcd56789012",
          "expiryMonth": 4,
          "expiryYear": 2030,
          "currency": "GBP",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(post("/payment").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.errors[0].code").value("CARD_NUMBER_NOT_NUMERIC"));
  }

  // ── POST /payment — bank unavailable ─────────────────────────────────────────

  @Test
  void whenBankUnavailableThen502Returned() throws Exception {
    when(bankGateway.processPayment(any()))
        .thenThrow(new BankUnavailableException("Bank down"));

    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(validPaymentRequest("2222405343248877")))
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.message").value("Bank service unavailable"));
  }

  // ── Security — no sensitive data in responses ─────────────────────────────────

  @Test
  void postResponseShouldNotContainCvvOrFullCardNumber() throws Exception {
    when(bankGateway.processPayment(any()))
        .thenReturn(new BankPaymentResult.Authorized("auth-xyz"));

    String response = mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(validPaymentRequest("2222405343248877")))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();

    Assertions.assertThat(response).doesNotContain("cvv");
    Assertions.assertThat(response).doesNotContain("123");          // cvv value
    Assertions.assertThat(response).doesNotContain("2222405343248877"); // full card
  }

  // ── Round-trip: POST then GET returns identical data ──────────────────────────

  @Test
  void postThenGetReturnsIdenticalPaymentData() throws Exception {
    when(bankGateway.processPayment(any()))
        .thenReturn(new BankPaymentResult.Authorized("auth-round-trip"));

    // POST a payment
    MvcResult postResult = mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(validPaymentRequest("2222405343248877")))
        .andExpect(status().isOk())
        .andReturn();

    String postBody = postResult.getResponse().getContentAsString();
    String id = com.jayway.jsonpath.JsonPath.read(postBody, "$.id");

    // GET the same payment and assert all fields match
    mvc.perform(get("/payment/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id))
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("8877"))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  // ── Helpers ────────────────────────────────────────────────────────────────────

  private String validPaymentRequest(String cardNumber) {
    return """
        {
          "cardNumber": "%s",
          "expiryMonth": 4,
          "expiryYear": 2030,
          "currency": "GBP",
          "amount": 100,
          "cvv": "123"
        }
        """.formatted(cardNumber);
  }
}
