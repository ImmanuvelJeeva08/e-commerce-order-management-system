package com.example.notification.entity;
import com.example.notification.domain.DeliveryStatus;
import com.example.notification.domain.NotificationChannel;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="notification_delivery", uniqueConstraints=@UniqueConstraint(name="uk_notification_event_channel", columnNames={"event_id","channel"}), indexes=@Index(name="idx_notification_due", columnList="status,next_attempt_at"))
public class NotificationDelivery {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private String id;
 @Column(name="event_id",nullable=false,length=64) private String eventId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private NotificationChannel channel;
 @Column(nullable=false) private String recipient;
 @Column(nullable=false,length=160) private String subject;
 @Lob @Column(nullable=false,columnDefinition="LONGTEXT") private String body;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private DeliveryStatus status;
 @Column(nullable=false) private int attempts;
 @Column(name="next_attempt_at",nullable=false) private LocalDateTime nextAttemptAt;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
 private LocalDateTime sentAt;
 @Column(length=1000) private String lastError;
 private String providerMessageId;
 protected NotificationDelivery() { }
 public NotificationDelivery(String eventId, NotificationChannel channel, String recipient, String subject, String body) {
  this.eventId=eventId; this.channel=channel; this.recipient=recipient; this.subject=subject; this.body=body;
  this.status=DeliveryStatus.PENDING; this.attempts=0; this.createdAt=LocalDateTime.now(); this.nextAttemptAt=this.createdAt;
 }
 public String getId(){return id;} public String getEventId(){return eventId;} public NotificationChannel getChannel(){return channel;}
 public String getRecipient(){return recipient;} public String getSubject(){return subject;} public String getBody(){return body;}
 public DeliveryStatus getStatus(){return status;} public int getAttempts(){return attempts;} public LocalDateTime getNextAttemptAt(){return nextAttemptAt;}
 public void processing(){status=DeliveryStatus.PROCESSING;}
 public void sent(String messageId, boolean simulated){
     status=simulated ? DeliveryStatus.SIMULATED : DeliveryStatus.SENT;
     providerMessageId=messageId;
     sentAt=LocalDateTime.now(); lastError=null;}
 public void failed(String error, int maxAttempts){attempts++; lastError=error==null?"Unknown provider error":error.substring(0,Math.min(950,error.length())); if(attempts>=maxAttempts){status=DeliveryStatus.FAILED;} else {status=DeliveryStatus.PENDING; nextAttemptAt=LocalDateTime.now().plusSeconds(Math.min(3600,30L*(1L<<Math.min(attempts,7))));}}
}
