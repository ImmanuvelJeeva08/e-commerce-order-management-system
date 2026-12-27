package com.example.notification.controller;
import org.springframework.web.bind.annotation.GetMapping; import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
@RestController
public class NotificationHealthController {
 @GetMapping("/internal/notifications/info") public Map<String,String> info(){return Map.of("service","notification-service","transport","kafka","channels","email,sms");}
}
