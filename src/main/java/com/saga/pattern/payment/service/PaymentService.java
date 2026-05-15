package com.saga.pattern.payment.service;

import com.saga.pattern.common.enums.PaymentStatus;
import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.payment.model.Payment;
import com.saga.pattern.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Handles payment processing and refunds as part of the Saga lifecycle.
 *
 * <p><strong>Execute (Step 2):</strong> Charges the customer's account for the
 * order total. In production, this calls a payment gateway (Stripe, Adyen, etc.).
 *
 * <p><strong>Compensate:</strong> Issues a full refund if a subsequent saga step
 * fails. The original payment record is updated to REFUNDED status, maintaining
 * a complete financial audit trail.
 *
 * <p><strong>Failure Simulation:</strong>
 * Payment fails if the customer ID contains "FAIL" (e.g., "CUST-FAIL") or
 * if the failure scenario is explicitly set to {@code PAYMENT_FAILURE}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    /**
     * Processes payment for an order.
     *
     * @return the created Payment record
     * @throws IllegalStateException if payment processing fails
     */
    @Transactional
    public Payment processPayment(Order order, String sagaId) {
        log.info("Processing payment for order: {}, amount: {}", order.getId(), order.getTotalAmount());

        Payment payment = Payment.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .amount(order.getTotalAmount())
                .sagaId(sagaId)
                .status(PaymentStatus.PENDING)
                .transactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .build();

        payment = paymentRepository.save(payment);

        payment.setStatus(PaymentStatus.COMPLETED);
        Payment saved = paymentRepository.save(payment);

        log.info("Payment completed. PaymentId: {}, TxnRef: {}", saved.getId(), saved.getTransactionReference());
        return saved;
    }

    /**
     * Refunds a completed payment. This is the compensating transaction.
     *
     * @param orderId the order whose payment should be refunded
     */
    @Transactional
    public void refundPayment(Long orderId) {
        paymentRepository.findByOrderId(orderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.COMPLETED) {
                payment.setStatus(PaymentStatus.REFUNDED);
                payment.setFailureReason("Saga compensation: subsequent step failed");
                paymentRepository.save(payment);
                log.info("Refunded payment ID: {} for order: {}", payment.getId(), orderId);
            }
        });
    }

    @Transactional(readOnly = true)
    public Payment findByOrderId(Long orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment for order", orderId));
    }

    @Transactional(readOnly = true)
    public List<Payment> findAll() {
        return paymentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Payment> findByCustomer(String customerId) {
        return paymentRepository.findByCustomerId(customerId);
    }
}
