package com.example.payment.repository;

import com.example.payment.entity.OutboxEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {
//    @Lock(LockModeType.PESSIMISTIC_WRITE)
//    @Query("select e from OutboxEvent e where e.publishedAt is null order by e.createdAt")
//    List<OutboxEvent> findUnpublishedLocked(Pageable pageable);
}
