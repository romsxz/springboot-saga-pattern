package com.saga.pattern.saga.repository;

import com.saga.pattern.common.enums.SagaStatus;
import com.saga.pattern.saga.model.SagaTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SagaTransactionRepository extends JpaRepository<SagaTransaction, String> {

    Optional<SagaTransaction> findByOrderId(Long orderId);

    List<SagaTransaction> findByStatus(SagaStatus status);
}
