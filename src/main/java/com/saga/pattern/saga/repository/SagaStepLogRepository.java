package com.saga.pattern.saga.repository;

import com.saga.pattern.saga.model.SagaStepLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SagaStepLogRepository extends JpaRepository<SagaStepLog, Long> {

    List<SagaStepLog> findBySagaIdOrderByExecutedAtAsc(String sagaId);
}
