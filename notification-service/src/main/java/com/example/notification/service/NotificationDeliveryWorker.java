package com.example.notification.service;
import com.example.notification.domain.DeliveryStatus;
import com.example.notification.domain.NotificationChannel;
import com.example.notification.entity.NotificationDelivery;
import com.example.notification.provider.*;
import com.example.notification.repository.NotificationDeliveryRepository;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class NotificationDeliveryWorker {

 private static final Logger log=LoggerFactory.getLogger(NotificationDeliveryWorker.class);

 private final NotificationDeliveryRepository repository;
 private final EmailSender emailSender;
 private final SmsSender smsSender;
 private final NotificationDeliveryStateService notificationDeliveryStateService;

     public NotificationDeliveryWorker(NotificationDeliveryRepository repository,EmailSender emailSender,
                                       SmsSender smsSender, NotificationDeliveryStateService notificationDeliveryStateService){
         this.repository=repository;
         this.emailSender=emailSender;
         this.smsSender=smsSender;
         this.notificationDeliveryStateService = notificationDeliveryStateService;
     }

     @Scheduled(fixedDelayString="${app.delivery.poll-ms:60000}")
     public void deliverPending(){
          List<NotificationDelivery> batch=repository.findTop50ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(List.of(DeliveryStatus.PENDING),LocalDateTime.now());
          for(NotificationDelivery d:batch){
               try {
                   System.out.println("POLLED = " +d.getRecipient());
                    DeliveryReceipt receipt=d.getChannel()==NotificationChannel.EMAIL?emailSender
                            .send(d.getRecipient(),d.getSubject(),d.getBody()):smsSender.send(d.getRecipient(),d.getBody());

                   notificationDeliveryStateService.markSent(d.getId(),receipt);
               } catch(Exception ex){
                   notificationDeliveryStateService.markFailed(d.getId(),ex);
                   log.warn("Notification delivery failed event={} channel={} attempt={}: {}",d.getEventId(),d.getChannel(),d.getAttempts()+1,ex.toString());
               }
          }
     }
}
