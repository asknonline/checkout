package com.checkout.payment.gateway.adapter.out.persistence;

import com.checkout.payment.gateway.domain.model.Payment;
import com.checkout.payment.gateway.domain.port.out.PaymentRepository;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryPaymentRepository implements PaymentRepository {

  private final ConcurrentHashMap<UUID, Payment> store = new ConcurrentHashMap<>();

  @Override
  public void save(Payment payment) {
    store.put(payment.getId(), payment);
  }

  @Override
  public Optional<Payment> findById(UUID id) {
    return Optional.ofNullable(store.get(id));
  }
}
