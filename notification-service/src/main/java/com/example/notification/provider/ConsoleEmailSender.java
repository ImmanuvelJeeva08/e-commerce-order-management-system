package com.example.notification.provider;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty; import org.springframework.stereotype.Component;
@Component
@ConditionalOnProperty(name="app.providers.email", havingValue="console", matchIfMissing=true)
public class ConsoleEmailSender implements EmailSender {
 private static final Logger log=LoggerFactory.getLogger(ConsoleEmailSender.class);
 public DeliveryReceipt send(String to,String subject,String text){log.info("[EMAIL SIMULATION] to={} subject={} body={}",to,subject,text); return new DeliveryReceipt("console-email",true);}
}
