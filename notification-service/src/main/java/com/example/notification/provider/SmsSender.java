package com.example.notification.provider;
public interface SmsSender { DeliveryReceipt send(String to, String text); }
