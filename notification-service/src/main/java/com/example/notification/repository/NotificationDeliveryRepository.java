package com.example.notification.repository;
import com.example.notification.entity.NotificationDelivery;
import com.example.notification.domain.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery,String> {
 boolean existsByEventIdAndChannel(String eventId, com.example.notification.domain.NotificationChannel channel);
 List<NotificationDelivery> findTop50ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(Collection<DeliveryStatus> statuses, LocalDateTime now);
}
