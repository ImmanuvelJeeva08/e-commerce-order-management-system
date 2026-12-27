package com.example.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class Dummy implements CommandLineRunner {

    @Value("${user.fullname}")
    private String name;

    @Value("${user.age}")
    private int age;

    @Value("${user.location:Bengaluru}")
    private String location;

    @Value("${user.default.name}")
    private String defaultName;

    @Override
    public void run(String... args) throws Exception {
        System.out.println(name);
        System.out.println(age);
        System.out.println(location);
        System.out.println(defaultName);
    }
}
