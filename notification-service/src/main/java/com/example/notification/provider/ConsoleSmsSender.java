package com.example.notification.provider;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty; import org.springframework.stereotype.Component;
@Component
@ConditionalOnProperty(name="app.providers.sms", havingValue="console", matchIfMissing=true)
public class ConsoleSmsSender implements SmsSender {
 private static final Logger log=LoggerFactory.getLogger(ConsoleSmsSender.class);
 public DeliveryReceipt send(String to,String text){log.info("[SMS SIMULATION] to={} body={}",to,text); return new DeliveryReceipt("console-sms",true);}
}
