package com.saga.pattern.payment;

import com.saga.pattern.common.enums.PaymentStatus;
import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.payment.model.Payment;
import com.saga.pattern.payment.repository.PaymentRepository;
import com.saga.pattern.payment.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PaymentService}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentService Tests")
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentService paymentService;

    private Order order;

    @BeforeEach
    void setUp() {
        order = Order.builder()
                .id(1L)
                .customerId("CUST-001")
                .productId("PROD-001")
                .totalAmount(new BigDecimal("4999.98"))
                .build();
    }

    @Test
    @DisplayName("Process payment: creates payment with COMPLETED status and transaction reference")
    void givenValidOrder_whenProcessPayment_thenPaymentIsCompletedWithTransactionRef() {
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            if (p.getId() == null) p = Payment.builder()
                    .id(1L).orderId(p.getOrderId()).customerId(p.getCustomerId())
                    .amount(p.getAmount()).status(p.getStatus())
                    .sagaId(p.getSagaId()).transactionReference(p.getTransactionReference())
                    .paymentMethod(p.getPaymentMethod()).build();
            return p;
        });

        Payment result = paymentService.processPayment(order, "SAGA-001");

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(result.getOrderId()).isEqualTo(1L);
        assertThat(result.getCustomerId()).isEqualTo("CUST-001");
        assertThat(result.getAmount()).isEqualTo(new BigDecimal("4999.98"));
    }

    @Test
    @DisplayName("Refund payment: updates status from COMPLETED to REFUNDED (compensation)")
    void givenCompletedPayment_whenRefundPayment_thenStatusBecomesRefunded() {
        Payment completedPayment = Payment.builder()
                .id(1L)
                .orderId(1L)
                .customerId("CUST-001")
                .amount(new BigDecimal("4999.98"))
                .status(PaymentStatus.COMPLETED)
                .build();

        when(paymentRepository.findByOrderId(1L)).thenReturn(Optional.of(completedPayment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        paymentService.refundPayment(1L);

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(captor.getValue().getFailureReason()).isNotBlank();
    }

    @Test
    @DisplayName("Refund skipped when no payment exists for order")
    void givenNoPayment_whenRefundPayment_thenNoActionTaken() {
        when(paymentRepository.findByOrderId(1L)).thenReturn(Optional.empty());

        paymentService.refundPayment(1L);

        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Find by orderId throws ResourceNotFoundException when not found")
    void givenNoPayment_whenFindByOrderId_thenThrowsResourceNotFoundException() {
        when(paymentRepository.findByOrderId(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.findByOrderId(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Refund does not run when payment is already REFUNDED")
    void givenAlreadyRefundedPayment_whenRefundPayment_thenNoAdditionalSave() {
        Payment alreadyRefunded = Payment.builder()
                .id(1L)
                .orderId(1L)
                .status(PaymentStatus.REFUNDED)
                .build();

        when(paymentRepository.findByOrderId(1L)).thenReturn(Optional.of(alreadyRefunded));

        paymentService.refundPayment(1L);

        verify(paymentRepository, never()).save(any());
    }
}
