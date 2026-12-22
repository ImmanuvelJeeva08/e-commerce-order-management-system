package com.example.e_commerce_order_management_system.service;

import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class DummyService {
    @Bulkhead(name = "getNum", type = Bulkhead.Type.THREADPOOL)
    public CompletableFuture<String> getNumber() {

        return CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(5000);
            } catch (Exception e) {
            }

            System.out.println("HI");
            return "HI";
        });
    }

    @Bulkhead(name = "getSting")
    public void getString(){
        System.out.println("HI");
    }

}
