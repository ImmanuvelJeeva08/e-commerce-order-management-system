package com.example.notification.provider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import java.util.Map;
@Component
@ConditionalOnProperty(name="app.providers.sms", havingValue="twilio")
public class TwilioSmsSender implements SmsSender {
 private final RestClient client; private final String accountSid; private final String from;
 public TwilioSmsSender(@Value("${app.providers.twilio.account-sid}") String sid,
   @Value("${app.providers.twilio.auth-token}") String token,
   @Value("${app.providers.twilio.from-number}") String from) {
  this.accountSid=sid; this.from=from; this.client=RestClient.builder().baseUrl("https://api.twilio.com")
   .defaultHeaders(h->h.setBasicAuth(sid,token)).build();
 }
 public DeliveryReceipt send(String to,String text) {
  var form=new LinkedMultiValueMap<String,String>(); form.add("To",to); form.add("From",from); form.add("Body",text);
  Map<?,?> response=client.post().uri("/2010-04-01/Accounts/{sid}/Messages.json",accountSid)
   .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
  Object sid=response==null?null:response.get("sid"); return new DeliveryReceipt(sid==null?null:sid.toString(),false);
 }
}
