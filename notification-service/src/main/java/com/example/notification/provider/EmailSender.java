package com.example.notification.provider;
public interface EmailSender { DeliveryReceipt send(String to, String subject, String text); }
